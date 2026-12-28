package com.tnc.tnc.magic.free.client;

import com.yelle233.voicecastaddon.client.audio.DtwMatcher;
import com.yelle233.voicecastaddon.client.audio.MfccExtractor;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.function.Predicate;

/** Adapts the upstream VoiceCastAddon 1.0.3 Forge recognition core to TN-C spell labels. */
final class VoiceCastTemplates {
    static final int LIMIT = 10;
    private static final int MAGIC = 0x544e4302, COEFFICIENTS = 13, MAX_FRAMES = 450, MAX_SAMPLES = 2048;
    private static final double UPSTREAM_LIMIT = 21.0;
    private static final MfccExtractor EXTRACTOR = new MfccExtractor();
    record Sample(String word, double[][] frames) {}
    private record Match(String word, double distance, double gap) {
        boolean accepted() {
            return word != null && distance <= UPSTREAM_LIMIT && gap >= 1.2;
        }
    }

    private VoiceCastTemplates() {}

    static double[][] extract(byte[] pcm, int rate) {
        if (rate < 8000 || rate > 192000 || pcm.length / 2L > rate * 6L) return null;
        int count = pcm.length / 2;
        int block = rate / 50;
        double[] levels = new double[(count + block - 1) / block];
        double peak = 0;
        for (int i = 0; i < levels.length; i++) {
            double sum = 0;
            int end = Math.min(count, (i + 1) * block);
            for (int j = i * block; j < end; j++) {
                int x = sampleAt(pcm, j);
                sum += x * x;
            }
            levels[i] = Math.sqrt(sum / (end - i * block));
            peak = Math.max(peak, levels[i]);
        }
        if (peak < 95) return null;
        double[] sorted = levels.clone();
        Arrays.sort(sorted);
        double floor = sorted[sorted.length / 5];
        double edge = Math.max(65, Math.max(peak * .075, Math.min(peak * .28, floor * 1.4 + 20)));
        int first = 0, last = levels.length - 1;
        while (first < last && levels[first] < edge) first++;
        while (last > first && levels[last] < edge) last--;
        if (last - first < 5) return null;

        int start = Math.max(0, first - 1) * block;
        int length = Math.min(count, (last + 2) * block) - start;
        int size = (int) (length * 16000L / rate);
        if (size < 2400 || size > 72000) return null;
        double[] mono = new double[size];
        for (int i = 0; i < size; i++) {
            long position = i * (long) rate;
            int left = start + (int) (position / 16000);
            if (rate >= 32000) {
                int right = start + (int) ((i + 1L) * rate / 16000);
                for (int j = left; j < right; j++) mono[i] += sampleAt(pcm, j);
                mono[i] /= (right - left) * 32768.0;
            } else {
                double fraction = (position % 16000) / 16000.0;
                mono[i] = (sampleAt(pcm, left) * (1 - fraction)
                        + sampleAt(pcm, Math.min(count - 1, left + 1)) * fraction) / 32768.0;
            }
        }
        return EXTRACTOR.extractFeatures(mono);
    }

    private static int sampleAt(byte[] pcm, int i) {
        return (pcm[i * 2] & 255) | (pcm[i * 2 + 1] << 8);
    }

    // MFCC C0 is the sum of log filter energies. It tracks microphone gain
    // and room noise much more strongly than the other twelve coefficients.
    static double[][] speech(double[][] input) {
        if (input == null || input.length < 10) return new double[0][];
        double[] energies = new double[input.length];
        for (int i = 0; i < input.length; i++) energies[i] = input[i][0];
        Arrays.sort(energies);
        double floor = energies[energies.length / 8];
        double peak = energies[energies.length * 9 / 10];
        double edge = floor + Math.min(34, (peak - floor) * .27);
        int start = 0, end = input.length;
        while (start < end && input[start][0] < edge) start++;
        while (end > start && input[end - 1][0] < edge) end--;
        start = Math.max(0, start - 3);
        end = Math.min(input.length, end + 3);
        if (end - start < 10) return new double[0][];
        double[][] result = new double[end - start][];
        for (int i = start; i < end; i++) {
            double[] frame = input[i].clone();
            frame[0] = .32 * (frame[0] - peak);
            result[i - start] = frame;
        }
        return result;
    }

    static String resolve(double[][] frames, List<Sample> bank, Predicate<String> allowed, boolean standaloneModifier) {
        if (frames == null || frames.length == 0 || bank.isEmpty()) return "";
        frames = speech(frames);
        if (frames.length == 0) return "";
        bank = bank.stream().filter(s -> allowed.test(s.word()) || SpellEcho.PREFIX.contains(s.word()))
                .map(s -> new Sample(s.word(), speech(s.frames())))
                .filter(s -> s.frames().length > 0).toList();
        var names = bank.stream().filter(s -> allowed.test(s.word()) && !SpellEcho.PREFIX.contains(s.word())).toList();
        var modifiers = bank.stream().filter(s -> SpellEcho.PREFIX.contains(s.word())).toList();
        Match whole = closest(frames, names);
        if (standaloneModifier) {
            Match modifier = closest(frames, modifiers);
            if (modifier.accepted() && modifier.distance() + 1 < whole.distance()) return modifier.word();
            if (whole.accepted() && whole.distance() + 1 >= modifier.distance()) return "";
        }

        String result = whole.accepted() ? whole.word() : "";
        double best = whole.accepted() ? whole.distance() : UPSTREAM_LIMIT;
        if (!names.isEmpty() && !modifiers.isEmpty() && frames.length >= 36 && best > 7) {
            int step = Math.max(8, frames.length / 12);
            for (int cut = 14; cut <= frames.length - 15; cut += step) {
                Match prefix = closest(Arrays.copyOfRange(frames, 0, cut), modifiers);
                if (!prefix.accepted()) continue;
                for (int skip : new int[]{0, 10, 18}) {
                    if (frames.length - cut - skip < 14) continue;
                    Match suffix = closest(Arrays.copyOfRange(frames, cut + skip, frames.length), names);
                    double distance = (prefix.distance() + suffix.distance()) * .5 + 3.0;
                    if (suffix.accepted() && distance < 16 && distance < best) {
                        best = distance;
                        result = prefix.word() + "的" + suffix.word();
                    }
                }
            }
        }
        return result;
    }

    private static Match closest(double[][] frames, List<Sample> bank) {
        Map<String, Double> scores = new HashMap<>();
        for (Sample sample : bank) {
            int len = sample.frames().length;
            if (frames.length > len * 2.8 || len > frames.length * 2.8) continue;
            scores.merge(sample.word(), DtwMatcher.calculateDistance(frames, sample.frames()), Math::min);
        }
        String winner = null;
        double best = Double.POSITIVE_INFINITY, second = best;
        for (var entry : scores.entrySet()) {
            double score = entry.getValue();
            if (score < best) {
                second = best;
                best = score;
                winner = entry.getKey();
            } else if (score < second) {
                second = score;
            }
        }
        return new Match(winner, best, second - best);
    }

    private static Path path(Path oldProfile) {
        return oldProfile.resolveSibling(oldProfile.getFileName() + ".voicecast");
    }

    static boolean exists(Path oldProfile) {
        return Files.isRegularFile(path(oldProfile));
    }

    static List<Sample> load(Path oldProfile) throws IOException {
        var all = new ArrayList<Sample>();
        Path file = path(oldProfile);
        if (!Files.isRegularFile(file)) return all;
        try (var in = new DataInputStream(new BufferedInputStream(Files.newInputStream(file)))) {
            if (in.readInt() != MAGIC) throw new IOException("Invalid VoiceCast profile");
            int count = in.readInt();
            if (count < 0 || count > MAX_SAMPLES) throw new IOException("Invalid VoiceCast sample count");
            for (int i = 0; i < count; i++) {
                String word = in.readUTF();
                int length = in.readUnsignedShort();
                if (word.isBlank() || word.length() > 128 || length < 10 || length > MAX_FRAMES) {
                    throw new IOException("Invalid VoiceCast sample");
                }
                double[][] frames = new double[length][COEFFICIENTS];
                for (double[] frame : frames) {
                    for (int c = 0; c < frame.length; c++) {
                        float coefficient = in.readFloat();
                        if (!Float.isFinite(coefficient)) throw new IOException("Invalid VoiceCast coefficient");
                        frame[c] = coefficient;
                    }
                }
                all.add(new Sample(word, frames));
            }
        }
        return all;
    }

    static synchronized void change(Path oldProfile, String word, double[][] frames) throws IOException {
        var all = load(oldProfile);
        if (frames == null) {
            all.removeIf(s -> s.word().equals(word));
        } else {
            var old = all.stream().filter(s -> s.word().equals(word)).toList();
            for (int i = 0; i <= old.size() - LIMIT; i++) all.remove(old.get(i));
            if (frames.length < 10 || frames.length > MAX_FRAMES || all.size() >= MAX_SAMPLES) {
                throw new IOException("VoiceCast sample exceeds profile limits");
            }
            all.add(new Sample(word, frames));
        }
        Path file = path(oldProfile);
        Files.createDirectories(file.getParent());
        Path temp = Files.createTempFile(file.getParent(), "voicecast-", ".tmp");
        try {
            try (var out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(temp)))) {
                out.writeInt(MAGIC);
                out.writeInt(all.size());
                for (Sample sample : all) {
                    out.writeUTF(sample.word());
                    out.writeShort(sample.frames().length);
                    for (double[] frame : sample.frames()) {
                        for (double value : frame) out.writeFloat((float) value);
                    }
                }
            }
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}

