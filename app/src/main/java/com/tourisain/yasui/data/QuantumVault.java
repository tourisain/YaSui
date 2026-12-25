package com.tourisain.yasui.data;

import org.bouncycastle.crypto.generators.Argon2BytesGenerator;
import org.bouncycastle.crypto.params.Argon2Parameters;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * YaSui's own post-quantum-hardened container.
 *
 * <p>AES-256-GCM provides 128-bit post-quantum security against Grover's
 * algorithm. The password is stretched with memory-hard Argon2id. The custom
 * magic and authenticated header make the container self-identifying and
 * interoperable only with software that implements this format.</p>
 */
public final class QuantumVault {
    public static final String EXTENSION = ".ysq";
    public static final String MIME_TYPE = "application/x-yasui-vault";

    private static final byte[] MAGIC = new byte[]{'Y', 'S', 'Q', '1'};
    private static final byte[] APP_TAG = new byte[]{'Y', 'a', 'S', 'u', 'i', 'P', 'Q', '1'};
    private static final int VERSION = 1;
    private static final int KDF_ARGON2ID = 1;
    private static final int SALT_SIZE = 16;
    private static final int NONCE_PREFIX_SIZE = 8;
    private static final int HEADER_SIZE = 56;
    private static final int CHUNK_SIZE = 4 * 1024 * 1024;
    private static final int MEMORY_KIB = 64 * 1024;
    private static final int ITERATIONS = 3;
    private static final int PARALLELISM = 2;
    private static final int TAG_BITS = 128;
    private static final int LAST_FLAG = 0x80000000;

    private QuantumVault() {}

    public static class InvalidPasswordException extends IOException {
        public InvalidPasswordException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    public static boolean looksLikeVault(byte[] prefix) {
        return prefix != null && prefix.length >= MAGIC.length &&
                Arrays.equals(Arrays.copyOf(prefix, MAGIC.length), MAGIC);
    }

    public static void encrypt(InputStream input, OutputStream output, char[] password) throws IOException {
        if (password == null || password.length == 0) {
            throw new IllegalArgumentException("Password is empty.");
        }
        byte[] salt = randomBytes(SALT_SIZE);
        byte[] noncePrefix = randomBytes(NONCE_PREFIX_SIZE);
        byte[] header = buildHeader(salt, noncePrefix, MEMORY_KIB, ITERATIONS, PARALLELISM, CHUNK_SIZE);
        byte[] key = deriveKey(password, salt, MEMORY_KIB, ITERATIONS, PARALLELISM);
        byte[] buffer = new byte[CHUNK_SIZE];
        int counter = 0;
        try {
            output.write(header);
            while (true) {
                int total = 0;
                while (total < buffer.length) {
                    int read = input.read(buffer, total, buffer.length - total);
                    if (read < 0) break;
                    total += read;
                }
                if (total <= 0) break;
                writeChunk(output, key, header, noncePrefix, counter++, total, false, buffer);
            }
            writeChunk(output, key, header, noncePrefix, counter, 0, true, buffer);
            output.flush();
        } finally {
            Arrays.fill(key, (byte) 0);
            Arrays.fill(buffer, (byte) 0);
            Arrays.fill(password, '\0');
        }
    }

    public static void decrypt(InputStream input, OutputStream output, char[] password) throws IOException {
        if (password == null || password.length == 0) {
            throw new IllegalArgumentException("Password is empty.");
        }
        byte[] header = new byte[HEADER_SIZE];
        readFully(input, header, 0, header.length);
        Header parsed = parseHeader(header);
        if (parsed.version != VERSION || parsed.kdf != KDF_ARGON2ID) {
            throw new IOException("Unsupported vault version.");
        }
        byte[] key = deriveKey(password, parsed.salt, parsed.memoryKib, parsed.iterations, parsed.parallelism);
        byte[] buffer = new byte[parsed.chunkSize];
        int counter = 0;
        boolean sawLast = false;
        try {
            while (!sawLast) {
                int word = readInt(input);
                if (word == -1) throw new EOFException("Truncated vault.");
                boolean last = (word & LAST_FLAG) != 0;
                int length = word & ~LAST_FLAG;
                if (length < 0 || length > parsed.chunkSize) {
                    throw new IOException("Invalid vault chunk.");
                }
                byte[] encrypted = new byte[length + TAG_BITS / 8];
                readFully(input, encrypted, 0, encrypted.length);
                byte[] plain = decryptChunk(key, header, word, parsed.noncePrefix, counter++, encrypted);
                if (plain.length != length) throw new IOException("Invalid vault chunk.");
                if (length > 0) output.write(plain, 0, plain.length);
                Arrays.fill(plain, (byte) 0);
                sawLast = last;
            }
            if (input.read() != -1) throw new IOException("Trailing vault data.");
            output.flush();
        } finally {
            Arrays.fill(key, (byte) 0);
            Arrays.fill(buffer, (byte) 0);
            Arrays.fill(password, '\0');
        }
    }

    private static void writeChunk(
            OutputStream output,
            byte[] key,
            byte[] header,
            byte[] noncePrefix,
            int counter,
            int length,
            boolean last,
            byte[] plain
    ) throws IOException {
        int word = length | (last ? LAST_FLAG : 0);
        byte[] encrypted;
        try {
            Cipher cipher = cipher(Cipher.ENCRYPT_MODE, key, noncePrefix, counter);
            cipher.updateAAD(header);
            cipher.updateAAD(intBytes(word));
            encrypted = cipher.doFinal(plain, 0, length);
        } catch (Exception error) {
            throw new IOException("Vault encryption failed.", error);
        }
        writeInt(output, word);
        output.write(encrypted);
    }

    private static byte[] decryptChunk(
            byte[] key,
            byte[] header,
            int word,
            byte[] noncePrefix,
            int counter,
            byte[] encrypted
    ) throws IOException {
        try {
            Cipher cipher = cipher(Cipher.DECRYPT_MODE, key, noncePrefix, counter);
            cipher.updateAAD(header);
            cipher.updateAAD(intBytes(word));
            return cipher.doFinal(encrypted);
        } catch (AEADBadTagException error) {
            throw new InvalidPasswordException("Wrong password or damaged vault.", error);
        } catch (Exception error) {
            throw new IOException("Vault decryption failed.", error);
        }
    }

    private static Cipher cipher(int mode, byte[] key, byte[] noncePrefix, int counter) throws Exception {
        byte[] nonce = new byte[12];
        System.arraycopy(noncePrefix, 0, nonce, 0, NONCE_PREFIX_SIZE);
        byte[] counterBytes = intBytes(counter);
        System.arraycopy(counterBytes, 0, nonce, NONCE_PREFIX_SIZE, 4);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(mode, new SecretKeySpec(key, "AES"), new GCMParameterSpec(TAG_BITS, nonce));
        return cipher;
    }

    private static byte[] deriveKey(
            char[] password,
            byte[] salt,
            int memoryKib,
            int iterations,
            int parallelism
    ) {
        Argon2Parameters parameters = new Argon2Parameters.Builder(Argon2Parameters.ARGON2_id)
                .withSalt(salt)
                .withMemoryAsKB(memoryKib)
                .withIterations(iterations)
                .withParallelism(parallelism)
                .withVersion(Argon2Parameters.ARGON2_VERSION_13)
                .build();
        Argon2BytesGenerator generator = new Argon2BytesGenerator();
        generator.init(parameters);
        byte[] key = new byte[32];
        byte[] passwordBytes = new String(password).getBytes(StandardCharsets.UTF_8);
        try {
            generator.generateBytes(passwordBytes, key);
            return key;
        } finally {
            Arrays.fill(passwordBytes, (byte) 0);
        }
    }

    private static byte[] buildHeader(
            byte[] salt,
            byte[] noncePrefix,
            int memoryKib,
            int iterations,
            int parallelism,
            int chunkSize
    ) throws IOException {
        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream(HEADER_SIZE);
        java.io.DataOutputStream data = new java.io.DataOutputStream(bytes);
        data.write(MAGIC);
        data.writeByte(VERSION);
        data.writeByte(KDF_ARGON2ID);
        data.writeByte(SALT_SIZE);
        data.writeByte(0);
        data.write(APP_TAG);
        data.write(salt);
        data.writeInt(memoryKib);
        data.writeInt(iterations);
        data.writeInt(parallelism);
        data.writeInt(chunkSize);
        data.write(noncePrefix);
        data.flush();
        byte[] header = bytes.toByteArray();
        if (header.length != HEADER_SIZE) throw new IOException("Invalid vault header size.");
        return header;
    }

    private static Header parseHeader(byte[] header) throws IOException {
        if (!looksLikeVault(header)) throw new IOException("Not a YaSui vault.");
        DataInputStream data = new DataInputStream(new ByteArrayInputStream(header));
        byte[] magic = new byte[4];
        data.readFully(magic);
        int version = data.readUnsignedByte();
        int kdf = data.readUnsignedByte();
        int saltSize = data.readUnsignedByte();
        data.readUnsignedByte();
        byte[] appTag = new byte[APP_TAG.length];
        data.readFully(appTag);
        if (!Arrays.equals(appTag, APP_TAG) || saltSize != SALT_SIZE) {
            throw new IOException("Invalid vault header.");
        }
        byte[] salt = new byte[SALT_SIZE];
        data.readFully(salt);
        int memoryKib = data.readInt();
        int iterations = data.readInt();
        int parallelism = data.readInt();
        int chunkSize = data.readInt();
        byte[] noncePrefix = new byte[NONCE_PREFIX_SIZE];
        data.readFully(noncePrefix);
        if (memoryKib < 8 * 1024 || memoryKib > 512 * 1024 ||
                iterations < 1 || iterations > 20 ||
                parallelism < 1 || parallelism > 16 ||
                chunkSize < 64 * 1024 || chunkSize > 16 * 1024 * 1024) {
            throw new IOException("Unsafe vault parameters.");
        }
        return new Header(version, kdf, salt, memoryKib, iterations, parallelism, chunkSize, noncePrefix);
    }

    private static byte[] randomBytes(int size) {
        byte[] bytes = new byte[size];
        new SecureRandom().nextBytes(bytes);
        return bytes;
    }

    private static byte[] intBytes(int value) {
        return new byte[]{
                (byte) (value >>> 24),
                (byte) (value >>> 16),
                (byte) (value >>> 8),
                (byte) value
        };
    }

    private static void writeInt(OutputStream output, int value) throws IOException {
        output.write(intBytes(value));
    }

    private static int readInt(InputStream input) throws IOException {
        int a = input.read();
        int b = input.read();
        int c = input.read();
        int d = input.read();
        if (a < 0 || b < 0 || c < 0 || d < 0) return -1;
        return (a << 24) | (b << 16) | (c << 8) | d;
    }

    private static void readFully(InputStream input, byte[] buffer, int offset, int length) throws IOException {
        int done = 0;
        while (done < length) {
            int read = input.read(buffer, offset + done, length - done);
            if (read < 0) throw new EOFException("Unexpected end of vault.");
            done += read;
        }
    }

    private static final class Header {
        final int version;
        final int kdf;
        final byte[] salt;
        final int memoryKib;
        final int iterations;
        final int parallelism;
        final int chunkSize;
        final byte[] noncePrefix;

        Header(
                int version,
                int kdf,
                byte[] salt,
                int memoryKib,
                int iterations,
                int parallelism,
                int chunkSize,
                byte[] noncePrefix
        ) {
            this.version = version;
            this.kdf = kdf;
            this.salt = salt;
            this.memoryKib = memoryKib;
            this.iterations = iterations;
            this.parallelism = parallelism;
            this.chunkSize = chunkSize;
            this.noncePrefix = noncePrefix;
        }
    }
}
