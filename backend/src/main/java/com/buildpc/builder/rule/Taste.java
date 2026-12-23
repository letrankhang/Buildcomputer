package com.buildpc.builder.rule;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.buildpc.builder.dto.Purpose;
import com.buildpc.builder.dto.Slot;

public record Taste(Map<Slot, Double> shares, Slot focus, int usefulRamGb, int usefulStorageGb) {

    private static final double FOCUS = 1.6;
    // Why: a build without a graphics card is worth as much as one with a very weak card.
    private static final double NO_GPU = 1_000_000;

    public static Taste of(Purpose purpose) {
        return switch (purpose) {
            case GAMING -> of(Slot.GPU, 32, 2000, 0.20, 0.10, 0.10, 0.45, 0.06, 0.05, 0.03, 0.01);
            case OFFICE -> of(Slot.CPU, 16, 1000, 0.40, 0.15, 0.17, 0, 0.17, 0.05, 0.05, 0.01);
            case GRAPHICS -> of(Slot.GPU, 64, 2000, 0.28, 0.10, 0.15, 0.30, 0.09, 0.04, 0.03, 0.01);
            case STREAMING -> of(Slot.CPU, 64, 2000, 0.30, 0.10, 0.12, 0.33, 0.07, 0.04, 0.03, 0.01);
        };
    }

    public Taste focused() {
        var changed = new EnumMap<>(shares);
        changed.merge(focus, FOCUS, (share, more) -> share * more);
        return new Taste(changed, focus, usefulRamGb, usefulStorageGb);
    }

    double worth(Slot slot, Candidate candidate) {
        return shares.get(slot) * Math.log(switch (slot) {
            case RAM -> Math.min(candidate.part().totalGigabytes(), usefulRamGb);
            case STORAGE -> Math.min(candidate.part().totalGigabytes(), usefulStorageGb);
            default -> candidate == null ? NO_GPU : candidate.cost();
        });
    }

    double worthOfRest(long money) {
        return (1 - shares.get(Slot.CPU) - shares.get(Slot.GPU)) * Math.log(money);
    }

    private static Taste of(Slot focus, int ram, int storage, double... shares) {
        var bySlot = new EnumMap<Slot, Double>(Slot.class);
        List.of(Slot.values()).forEach(slot -> bySlot.put(slot, shares[slot.ordinal()]));
        return new Taste(bySlot, focus, ram, storage);
    }
}
