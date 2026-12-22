package com.buildpc.builder.rule;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import com.buildpc.builder.dto.Slot;

public record PcBuild(Map<Slot, List<Part>> parts) {

    public boolean lacks(Slot slot) {
        return all(slot).isEmpty();
    }

    public List<Part> all(Slot slot) {
        return parts.getOrDefault(slot, List.of());
    }

    public Part only(Slot slot) {
        return all(slot).getFirst();
    }

    public PcBuild with(Slot slot, Part part) {
        var changed = new EnumMap<Slot, List<Part>>(Slot.class);
        changed.putAll(parts);
        var kept = slot.isRepeatable() ? all(slot) : List.<Part>of();
        var same = kept.stream().filter(other -> other.variantId() == part.variantId()).mapToInt(Part::quantity).sum();
        changed.put(slot, Stream.concat(kept.stream().filter(other -> other.variantId() != part.variantId()),
                Stream.of(part.times(part.quantity() + same))).toList());
        return new PcBuild(changed);
    }

    public List<Slot> missing() {
        return Stream.of(Slot.values()).filter(this::lacks).filter(slot -> slot.isAlwaysRequired()
                || slot == Slot.GPU && !lacks(Slot.CPU) && !only(Slot.CPU).is("has_igpu")
                || slot == Slot.COOLER && !lacks(Slot.CPU) && !only(Slot.CPU).is("includes_cooler")).toList();
    }
}
