package com.tnc.tnc.magic.free.client;

import com.tnc.tnc.client.ui.ArcaneGui;
import com.tnc.tnc.library.LibraryRehearsal;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.io.ByteArrayOutputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class EchoScreen extends Screen {
    private final Screen parent;
    private final List<String> recorded = FreeMagicVoice.recordedWords();
    private final Path file=FreeMagicVoice.echoPath();
    private final List<String> words=new ArrayList<>();
    private String current,info="读完整个词，停顿后自动结束。";
    private int left,top;
    private volatile boolean recording,abort,finishRequested;
    private volatile int meter;
    private boolean confirm;
    public EchoScreen(Screen parent,String phrase){
        super(Component.literal("回声卷 · 个人读音"));
        this.parent=parent;this.current=phrase;
        words.add(phrase);
        var available=LibraryRehearsal.modifiers(net.minecraft.client.Minecraft.getInstance().player,phrase);
        for(String word:SpellEcho.PREFIX)if(available.contains(word))words.add(word);
    }
    private void button(int x,int y,int w,String text,Runnable run,boolean enabled){
        addRenderableWidget(Button.builder(Component.literal(text),b->run.run()).bounds(left+x,top+y,w,17).build()).active=enabled;
    }
    @Override protected void init(){
        left=(width-300)/2;top=(height-198)/2;
        List<VoiceCastTemplates.Sample> bank;
        try {
            bank = VoiceCastTemplates.load(file);
        } catch (java.io.IOException ex) {
            bank = List.of();
            info = "新版读音档案无法读取，已保留原文件。";
        }
        boolean hasLegacy;
        try {
            hasLegacy = !SpellEcho.load(file).isEmpty();
        } catch (java.io.UncheckedIOException failure) {
            hasLegacy = false;
        }
        for(int i=0;i<words.size();i++){
            String word=words.get(i);
            long n=bank.stream().filter(s->s.word().equals(word)).count();
            button(12+i%4*69,59+i/4*19,67,font.plainSubstrByWidth(word,42)+" "+n+"/"+VoiceCastTemplates.LIMIT,()->{
                current=word;confirm=false;info="读完整个词，停顿后自动结束。";rebuildWidgets();
            },!recording&&!current.equals(word));
        }
        button(12,163,65,recording?"结束录音":"录入",()->start(false),true);
        button(79,163,65,"试读",()->start(true),!recording&&(!bank.isEmpty()||hasLegacy));
        button(146,163,77,confirm?"确认清除":"清除此词",()->{
            if(!confirm){confirm=true;info="附加词由所有法术共用，再按一次清除。";}
            else{
                try{VoiceCastTemplates.change(file,current,null);SpellEcho.change(file,current,null);info="已清除，恢复普通识别。";}
                catch(Exception e){info="清除失败，请检查本地文件。";}
                confirm=false;
            }
            rebuildWidgets();
        },!recording);
        button(225,163,63,"回到笔记",this::onClose,true);
    }
    private static final org.slf4j.Logger LOGGER = com.mojang.logging.LogUtils.getLogger();
    private static final int FRAME_MS = 40;
    private static final int SETTLE_FRAMES = 6;
    private static final int CALIBRATION_FRAMES = 8;
    private static final int PAUSE_FRAMES = 14;

    private void start(boolean preview) {
        if (recording) {
            finishRequested = true;
            return;
        }
        String word = current;
        confirm = false;
        abort = false;
        finishRequested = false;
        recording = true;
        info = "正在打开麦克风…";
        rebuildWidgets();
        Thread worker = new Thread(() -> capture(word, preview), "TNC personal incantation");
        worker.setDaemon(true);
        worker.start();
    }

    private void capture(String word, boolean preview) {
        String outcome;
        try {
            Utterance sample = readSample(word, preview);
            outcome = abort ? "已取消。" : saveOrPreview(word, preview, sample);
        } catch (CaptureFailure failure) {
            LOGGER.info("Personal incantation capture: {}", failure.getMessage());
            outcome = failure.getMessage();
        } catch (RuntimeException failure) {
            LOGGER.warn("Personal incantation microphone capture failed", failure);
            outcome = "麦克风读取失败，请检查系统录音设备。";
        }
        String status = outcome;
        minecraft.execute(() -> {
            recording = false;
            meter = 0;
            info = abort ? "已取消。" : status;
            if (minecraft.screen == this) rebuildWidgets();
        });
    }

    private record Utterance(byte[] pcm, int rate) {}

    private Utterance readSample(String word, boolean preview) throws CaptureFailure {
        try (var mic = FreeMagicVoice.openEchoMic()) {
            if (mic == null) throw new CaptureFailure("麦克风打不开，请检查权限或其他录音程序。");
            int rate = (int) mic.getFormat().getSampleRate();
            byte[] frame = new byte[rate * FRAME_MS / 1000 * 2];
            mic.start();
            mic.flush();
            long deadline = System.nanoTime() + 6_000_000_000L;
            minecraft.execute(() -> info = "正在测量环境音，请稍等…");
            for (int i = 0; i < SETTLE_FRAMES; i++) {
                if (!readFrame(mic, frame, deadline)) return null;
            }

            double[] baseline = new double[CALIBRATION_FRAMES];
            for (int i = 0; i < baseline.length; i++) {
                if (!readFrame(mic, frame, deadline)) return null;
                baseline[i] = rms(frame);
            }
            java.util.Arrays.sort(baseline);
            double noise = baseline[baseline.length / 2 - 1];
            double threshold = Math.max(95, noise * 1.5 + 28);
            minecraft.execute(() -> info = preview
                    ? "现在念术名或组合咒语。"
                    : "现在请念「" + word + "」，念完停顿。");

            var pcm = new ByteArrayOutputStream();
            int firstVoice = -1, lastVoice = -1, voiced = 0;
            deadline = System.nanoTime() + 5_500_000_000L;
            for (int i = 0; i < 130 && !finishRequested && System.nanoTime() < deadline; i++) {
                if (!readFrame(mic, frame, deadline)) break;
                pcm.writeBytes(frame);
                double level = rms(frame);
                meter = (int) level;
                if (level >= threshold) {
                    if (firstVoice < 0 || voiced < 3 && i - lastVoice > 3) {
                        firstVoice = i;
                        voiced = 0;
                    }
                    lastVoice = i;
                    voiced++;
                } else if (voiced >= 3 && i - lastVoice >= PAUSE_FRAMES) {
                    break;
                }
            }
            if (abort) return null;
            LOGGER.info("Personal incantation level: baseline={}, threshold={}, voicedFrames={}",
                    (int) noise, (int) threshold, voiced);
            if (voiced < 3) throw new CaptureFailure("没检测到清晰读音，请看音量条并靠近麦克风。");
            int start = Math.max(0, firstVoice - 2) * frame.length;
            int end = Math.min(pcm.size(), (lastVoice + 3) * frame.length);
            if (!preview && end - start > Math.max(rate * 3, word.length() * rate)) {
                throw new CaptureFailure("录到的声音太长，请只念当前选中的词。");
            }
            return new Utterance(java.util.Arrays.copyOfRange(pcm.toByteArray(), start, end), rate);
        }
    }

    private boolean readFrame(javax.sound.sampled.TargetDataLine mic, byte[] frame, long deadline)
            throws CaptureFailure {
        int offset = 0;
        while (!abort && offset < frame.length) {
            if (System.nanoTime() >= deadline) {
                if (offset == 0) return false;
                throw new CaptureFailure("麦克风没有持续送入声音，请切换录音设备。");
            }
            int available = Math.min(mic.available(), frame.length - offset) & ~1;
            if (available == 0) {
                java.util.concurrent.locks.LockSupport.parkNanos(4_000_000L);
                continue;
            }
            int read = mic.read(frame, offset, available);
            if (read <= 0) throw new CaptureFailure("麦克风输入中断，请重新录入。");
            offset += read;
        }
        return !abort;
    }

    static double rms(byte[] frame) {
        double sum = 0;
        for (int i = 0; i + 1 < frame.length; i += 2) {
            int value = (frame[i] & 255) + (frame[i + 1] << 8);
            sum += value * value;
        }
        return Math.sqrt(sum * 2 / frame.length);
    }

    private String saveOrPreview(String word, boolean preview, Utterance speech) {
        if (speech == null) return "没有收到完整麦克风采样，请重试。";
        var frames = VoiceCastTemplates.extract(speech.pcm(), speech.rate());
        if (frames == null) return "读音太短或太轻，请把整个词读清楚。";
        try {
            if (preview) {
                String match = VoiceCastTemplates.resolve(frames, VoiceCastTemplates.load(file), recorded::contains, true);
                if (match.isBlank()) {
                    var old = SpellEcho.load(file).stream()
                            .filter(s -> recorded.contains(s.word()) || SpellEcho.PREFIX.contains(s.word())).toList();
                    match = SpellEcho.resolve(SpellEcho.extract(speech.pcm(), speech.rate()), old, "");
                }
                return match.isBlank() ? "试读未命中。可再录几次不同语速。" : "全笔记试读命中「" + match + "」";
            }
            VoiceCastTemplates.change(file, word, frames);
            return "已保存原版识别样本。可再录，最多保留十次。";
        } catch (java.io.IOException | java.io.UncheckedIOException failure) {
            LOGGER.warn("Personal incantation profile could not be accessed", failure);
            return "读音档案读写失败，请检查本地配置目录。";
        }
    }

    private static final class CaptureFailure extends Exception {
        CaptureFailure(String message) {
            super(message);
        }
    }

    @Override public void removed(){abort=true;}
    @Override public void onClose(){abort=true;minecraft.setScreen(parent);}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void render(GuiGraphics g,int x,int y,float p){
        renderBackground(g);ArcaneGui.proportionalFrame(g,left,top,300,198);
        g.drawCenteredString(font,getTitle(),left+150,top+14,ArcaneGui.GOLD);
        g.drawCenteredString(font,font.plainSubstrByWidth("「"+current+"」",270),left+150,top+33,ArcaneGui.CYAN);
        g.fill(left+14,top+49,left+286,top+51,0xff604931);
        g.fill(left+14,top+49,left+14+Math.min(272,meter/6),top+51,ArcaneGui.CYAN);
        g.drawCenteredString(font,font.plainSubstrByWidth(info,276),left+150,top+106,ArcaneGui.TEXT);
        g.drawString(font,"附加词可跨术式共用。连读时先念附加词，再念术名。",left+14,top+126,ArcaneGui.DIM);
        g.drawString(font,"新版录音独立保存，旧样本仍可用于识别。",left+14,top+141,ArcaneGui.DIM);
        super.render(g,x,y,p);
    }
}
