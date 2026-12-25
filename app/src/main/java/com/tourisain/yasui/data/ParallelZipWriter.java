package com.tourisain.yasui.data;

import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.zip.CRC32;
import java.util.zip.Deflater;

/**
 * A small, sequential-container / parallel-deflate ZIP writer.
 *
 * <p>Compression is done on a bounded thread pool into temporary raw-deflate
 * files. The ZIP container is then written in one sequential pass using data
 * descriptors, so the destination can be a MediaStore OutputStream.</p>
 */
public final class ParallelZipWriter {
    public interface Entry {
        String name();
        long size();
        long modified();
        InputStream open() throws IOException;
    }

    public interface Progress {
        void onProgress(float fraction);
    }

    private static final int BUFFER_SIZE = 256 * 1024;
    private static final long MAX_SOURCE_SIZE = 3_600_000_000L;
    private static final int MAX_ENTRIES = 4096;

    private ParallelZipWriter() {}

    public static boolean isEligible(List<Entry> entries) {
        if (entries.size() < 2 || entries.size() > MAX_ENTRIES) return false;
        long total = 0;
        for (Entry entry : entries) {
            if (entry.size() < 0 || entry.size() > MAX_SOURCE_SIZE) return false;
            total += entry.size();
            if (total > MAX_SOURCE_SIZE) return false;
        }
        return true;
    }

    public static void write(
            OutputStream destination,
            List<Entry> entries,
            int level,
            int threadCount,
            File tempDir,
            Progress progress
    ) throws IOException {
        if (!isEligible(entries)) {
            throw new IOException("ZIP64 is required for this input.");
        }
        if (!tempDir.exists() && !tempDir.mkdirs()) {
            throw new IOException("Could not create ZIP temporary directory.");
        }
        int threads = Math.max(1, Math.min(threadCount, entries.size()));
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        List<File> tempFiles = new ArrayList<>();
        try {
            List<Future<Prepared>> futures = new ArrayList<>(entries.size());
            long totalBytes = 0;
            for (Entry entry : entries) totalBytes += Math.max(0, entry.size());
            final long total = Math.max(1, totalBytes);
            final AtomicLong doneBytes = new AtomicLong();
            final AtomicInteger doneEntries = new AtomicInteger();

            for (int i = 0; i < entries.size(); i++) {
                final int index = i;
                final Entry entry = entries.get(i);
                futures.add(pool.submit(() -> {
                    Prepared prepared = compress(entry, index, level, tempDir);
                    long done = doneBytes.addAndGet(prepared.uncompressedSize);
                    doneEntries.incrementAndGet();
                    if (progress != null) {
                        progress.onProgress(Math.min(1f, (float) done / total));
                    }
                    return prepared;
                }));
            }

            List<Prepared> prepared = new ArrayList<>(entries.size());
            try {
                for (Future<Prepared> future : futures) {
                    Prepared item = future.get();
                    prepared.add(item);
                    tempFiles.add(item.deflatedFile);
                }
            } catch (Exception error) {
                for (Future<Prepared> future : futures) future.cancel(true);
                throw new IOException("ZIP compression failed.", error);
            }

            CountingOutputStream out = new CountingOutputStream(
                    new BufferedOutputStream(destination, BUFFER_SIZE)
            );
            ByteArrayOutputStream central = new ByteArrayOutputStream();
            for (Prepared item : prepared) {
                long localOffset = out.count;
                writeLocalHeader(out, item);
                copyFile(item.deflatedFile, out);
                writeInt(out, 0x08074b50);
                writeInt(out, (int) item.crc);
                writeInt(out, (int) item.compressedSize);
                writeInt(out, (int) item.uncompressedSize);
                writeCentralEntry(central, item, localOffset);
            }
            long centralOffset = out.count;
            byte[] centralBytes = central.toByteArray();
            out.write(centralBytes);
            writeEndOfCentralDirectory(out, prepared.size(), centralBytes.length, centralOffset);
            out.flush();
            if (progress != null) progress.onProgress(1f);
        } finally {
            pool.shutdownNow();
            try {
                pool.awaitTermination(2, TimeUnit.SECONDS);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            for (File file : tempFiles) file.delete();
            for (File file : tempDir.listFiles((dir, name) -> name.startsWith("entry-") && name.endsWith(".deflate"))) {
                file.delete();
            }
        }
    }

    private static Prepared compress(Entry entry, int index, int level, File tempDir) throws IOException {
        File temp = new File(tempDir, "entry-" + index + ".deflate");
        CRC32 crc = new CRC32();
        long uncompressed = 0;
        Deflater deflater = new Deflater(level, true);
        byte[] inputBuffer = new byte[BUFFER_SIZE];
        byte[] outputBuffer = new byte[BUFFER_SIZE];
        try (InputStream input = entry.open();
             OutputStream output = new BufferedOutputStream(new FileOutputStream(temp), BUFFER_SIZE)) {
            if (input == null) throw new IOException("Could not open " + entry.name());
            while (true) {
                int read = input.read(inputBuffer);
                if (read < 0) break;
                crc.update(inputBuffer, 0, read);
                uncompressed += read;
                deflater.setInput(inputBuffer, 0, read);
                while (!deflater.needsInput()) {
                    int produced = deflater.deflate(outputBuffer);
                    if (produced > 0) output.write(outputBuffer, 0, produced);
                }
            }
            deflater.finish();
            while (!deflater.finished()) {
                int produced = deflater.deflate(outputBuffer);
                if (produced > 0) output.write(outputBuffer, 0, produced);
            }
        } finally {
            deflater.end();
        }
        long compressed = temp.length();
        if (compressed > 0xffffffffL || uncompressed > 0xffffffffL) {
            throw new IOException("ZIP64 is required for " + entry.name());
        }
        return new Prepared(entry, temp, crc.getValue(), compressed, uncompressed);
    }

    private static void writeLocalHeader(OutputStream out, Prepared item) throws IOException {
        byte[] name = item.entry.name().getBytes(StandardCharsets.UTF_8);
        int time = dosTime(item.entry.modified());
        int date = dosDate(item.entry.modified());
        writeInt(out, 0x04034b50);
        writeShort(out, 20);
        writeShort(out, 0x0808);
        writeShort(out, 8);
        writeShort(out, time);
        writeShort(out, date);
        writeInt(out, 0);
        writeInt(out, 0);
        writeInt(out, 0);
        writeShort(out, name.length);
        writeShort(out, 0);
        out.write(name);
    }

    private static void writeCentralEntry(ByteArrayOutputStream out, Prepared item, long localOffset) throws IOException {
        byte[] name = item.entry.name().getBytes(StandardCharsets.UTF_8);
        int time = dosTime(item.entry.modified());
        int date = dosDate(item.entry.modified());
        writeInt(out, 0x02014b50);
        writeShort(out, 20);
        writeShort(out, 20);
        writeShort(out, 0x0808);
        writeShort(out, 8);
        writeShort(out, time);
        writeShort(out, date);
        writeInt(out, (int) item.crc);
        writeInt(out, (int) item.compressedSize);
        writeInt(out, (int) item.uncompressedSize);
        writeShort(out, name.length);
        writeShort(out, 0);
        writeShort(out, 0);
        writeShort(out, 0);
        writeShort(out, 0);
        writeInt(out, 0);
        writeInt(out, (int) localOffset);
        out.write(name);
    }

    private static void writeEndOfCentralDirectory(OutputStream out, int count, int centralSize, long centralOffset) throws IOException {
        writeInt(out, 0x06054b50);
        writeShort(out, 0);
        writeShort(out, 0);
        writeShort(out, count);
        writeShort(out, count);
        writeInt(out, centralSize);
        writeInt(out, (int) centralOffset);
        writeShort(out, 0);
    }

    private static void copyFile(File file, OutputStream output) throws IOException {
        try (InputStream input = new java.io.BufferedInputStream(new java.io.FileInputStream(file), BUFFER_SIZE)) {
            byte[] buffer = new byte[BUFFER_SIZE];
            int read;
            while ((read = input.read(buffer)) >= 0) {
                if (read > 0) output.write(buffer, 0, read);
            }
        }
    }

    private static int dosTime(long millis) {
        Calendar value = Calendar.getInstance();
        value.setTimeInMillis(millis > 0 ? millis : System.currentTimeMillis());
        return (value.get(Calendar.HOUR_OF_DAY) << 11) |
                (value.get(Calendar.MINUTE) << 5) |
                (value.get(Calendar.SECOND) / 2);
    }

    private static int dosDate(long millis) {
        Calendar value = Calendar.getInstance();
        value.setTimeInMillis(millis > 0 ? millis : System.currentTimeMillis());
        int year = Math.max(1980, value.get(Calendar.YEAR));
        return ((year - 1980) << 9) |
                ((value.get(Calendar.MONTH) + 1) << 5) |
                value.get(Calendar.DAY_OF_MONTH);
    }

    private static void writeShort(OutputStream out, int value) throws IOException {
        out.write(value & 0xff);
        out.write((value >>> 8) & 0xff);
    }

    private static void writeInt(OutputStream out, int value) throws IOException {
        out.write(value & 0xff);
        out.write((value >>> 8) & 0xff);
        out.write((value >>> 16) & 0xff);
        out.write((value >>> 24) & 0xff);
    }

    private static final class Prepared {
        final Entry entry;
        final File deflatedFile;
        final long crc;
        final long compressedSize;
        final long uncompressedSize;

        Prepared(Entry entry, File deflatedFile, long crc, long compressedSize, long uncompressedSize) {
            this.entry = entry;
            this.deflatedFile = deflatedFile;
            this.crc = crc;
            this.compressedSize = compressedSize;
            this.uncompressedSize = uncompressedSize;
        }
    }

    private static final class CountingOutputStream extends FilterOutputStream {
        long count;

        CountingOutputStream(OutputStream out) {
            super(out);
        }

        @Override
        public void write(int value) throws IOException {
            out.write(value);
            count++;
        }

        @Override
        public void write(byte[] buffer, int offset, int length) throws IOException {
            out.write(buffer, offset, length);
            count += length;
        }
    }
}
