package com.deeply.gankura.data;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

import java.util.List;
import java.util.function.Supplier;

/**
 * レアドロップ通知で鳴らすサウンドのプリセット。
 * 複数音を tick 遅延つきで順番に鳴らすことで、Hypixel SkyBlock 公式のレアドロップメロディなども再現する。
 */
public enum RareDropSound {

    LEVEL_UP("Level Up (Default)", List.of(
            Note.of(0, () -> SoundEvents.PLAYER_LEVELUP, 1.00f, 0.50f)
    )),

    // Hypixel SkyBlock 公式の通常レアドロップ音 (サーバーパケット実測値)
    // A3 -> D4 -> G4 -> A4 の 4 音 (4 tick 間隔) に experience_orb.pickup と 2 tick 後の半音量エコーを重ねる
    SKYBLOCK_RARE_DROP("SkyBlock Rare Drop", List.of(
            Note.of(0, () -> SoundEvents.NOTE_BLOCK_PLING.value(), 0.80f, 0.587302f),
            Note.of(0, () -> SoundEvents.EXPERIENCE_ORB_PICKUP, 0.20f, 0.698413f),
            Note.of(2, () -> SoundEvents.NOTE_BLOCK_PLING.value(), 0.40f, 0.587302f),
            Note.of(4, () -> SoundEvents.NOTE_BLOCK_PLING.value(), 0.80f, 0.793651f),
            Note.of(4, () -> SoundEvents.EXPERIENCE_ORB_PICKUP, 0.20f, 0.936508f),
            Note.of(6, () -> SoundEvents.NOTE_BLOCK_PLING.value(), 0.40f, 0.793651f),
            Note.of(8, () -> SoundEvents.NOTE_BLOCK_PLING.value(), 0.80f, 1.047619f),
            Note.of(8, () -> SoundEvents.EXPERIENCE_ORB_PICKUP, 0.20f, 1.253968f),
            Note.of(10, () -> SoundEvents.NOTE_BLOCK_PLING.value(), 0.40f, 1.047619f),
            Note.of(12, () -> SoundEvents.NOTE_BLOCK_PLING.value(), 0.80f, 1.174603f),
            Note.of(12, () -> SoundEvents.EXPERIENCE_ORB_PICKUP, 0.20f, 1.412698f),
            Note.of(14, () -> SoundEvents.NOTE_BLOCK_PLING.value(), 0.40f, 1.174603f)
    )),

    // SkyBlock の pling + orb + エコーの質感を引き継ぎ、高音の和音クライマックスまで伸ばした RNG 風ファンファーレ
    RNG_FANFARE("RNG Fanfare", List.of(
            Note.of(0, () -> SoundEvents.NOTE_BLOCK_PLING.value(), 0.80f, 0.587302f),
            Note.of(0, () -> SoundEvents.EXPERIENCE_ORB_PICKUP, 0.20f, 0.698413f),
            Note.of(2, () -> SoundEvents.NOTE_BLOCK_PLING.value(), 0.40f, 0.587302f),
            Note.of(4, () -> SoundEvents.NOTE_BLOCK_PLING.value(), 0.80f, 0.793651f),
            Note.of(4, () -> SoundEvents.EXPERIENCE_ORB_PICKUP, 0.20f, 0.936508f),
            Note.of(6, () -> SoundEvents.NOTE_BLOCK_PLING.value(), 0.40f, 0.793651f),
            Note.of(8, () -> SoundEvents.NOTE_BLOCK_PLING.value(), 0.80f, 1.047619f),
            Note.of(8, () -> SoundEvents.EXPERIENCE_ORB_PICKUP, 0.20f, 1.253968f),
            Note.of(10, () -> SoundEvents.NOTE_BLOCK_PLING.value(), 0.40f, 1.047619f),
            Note.of(12, () -> SoundEvents.NOTE_BLOCK_PLING.value(), 0.80f, 1.174603f),
            Note.of(12, () -> SoundEvents.EXPERIENCE_ORB_PICKUP, 0.20f, 1.412698f),
            Note.of(14, () -> SoundEvents.NOTE_BLOCK_PLING.value(), 0.40f, 1.174603f),
            Note.of(16, () -> SoundEvents.NOTE_BLOCK_PLING.value(), 0.85f, 1.587401f),
            Note.of(16, () -> SoundEvents.EXPERIENCE_ORB_PICKUP, 0.25f, 1.887749f),
            Note.of(18, () -> SoundEvents.NOTE_BLOCK_PLING.value(), 0.40f, 1.587401f),
            Note.of(20, () -> SoundEvents.NOTE_BLOCK_PLING.value(), 0.95f, 2.000000f),
            Note.of(20, () -> SoundEvents.NOTE_BLOCK_BELL.value(), 0.50f, 1.587401f),
            Note.of(20, () -> SoundEvents.PLAYER_LEVELUP, 0.65f, 1.20f),
            Note.of(22, () -> SoundEvents.NOTE_BLOCK_PLING.value(), 0.45f, 2.000000f)
    )),

    CRYSTAL_CHIME("Crystal Chime", List.of(
            Note.of(0, () -> SoundEvents.NOTE_BLOCK_CHIME.value(), 0.90f, 0.793701f),
            Note.of(3, () -> SoundEvents.NOTE_BLOCK_CHIME.value(), 0.90f, 1.000000f),
            Note.of(6, () -> SoundEvents.NOTE_BLOCK_CHIME.value(), 0.90f, 1.189207f),
            Note.of(9, () -> SoundEvents.NOTE_BLOCK_CHIME.value(), 1.00f, 1.587401f),
            Note.of(9, () -> SoundEvents.NOTE_BLOCK_BELL.value(), 0.70f, 1.587401f)
    )),

    XP_ORB_CHIME("XP Orb Chime", List.of(
            Note.of(0, () -> SoundEvents.EXPERIENCE_ORB_PICKUP, 0.85f, 0.90f),
            Note.of(3, () -> SoundEvents.EXPERIENCE_ORB_PICKUP, 0.90f, 1.20f),
            Note.of(6, () -> SoundEvents.EXPERIENCE_ORB_PICKUP, 1.00f, 1.55f)
    )),

    CHALLENGE_COMPLETE("Challenge Fanfare", List.of(
            Note.of(0, () -> SoundEvents.UI_TOAST_CHALLENGE_COMPLETE.value(), 0.90f, 1.00f)
    )),

    TOTEM("Totem", List.of(
            Note.of(0, () -> SoundEvents.TOTEM_USE, 0.70f, 1.00f)
    )),

    NONE("None (Mute)", List.of());

    public record Note(int delayTicks, Supplier<SoundEvent> soundSupplier, float volume, float pitch) {
        static Note of(int delayTicks, Supplier<SoundEvent> soundSupplier, float volume, float pitch) {
            return new Note(delayTicks, soundSupplier, volume, pitch);
        }

        public SoundEvent sound() {
            return soundSupplier.get();
        }
    }

    private final String label;
    private final List<Note> notes;

    RareDropSound(String label, List<Note> notes) {
        this.label = label;
        this.notes = notes;
    }

    public List<Note> notes() {
        return notes;
    }

    @Override
    public String toString() {
        return label;
    }
}
