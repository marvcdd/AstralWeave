package com.astralweave.projection;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;

/**
 * Three complete multiblock blueprints shipped with Astral Weave.
 *
 * <p>Each layer is written top-to-bottom as seen from north (+Z rows going south), characters
 * along a row run west-to-east. {@code '.'} means air; every other character must be defined in
 * the palette string ({@code C=namespace:block_id;...}). The anchor is the block the player clicks
 * with a projector: it is always a real block of the structure, so the projection always has a
 * physical reference point.</p>
 */
public enum Blueprint {
    STARHAVEN_OBSERVATORY(
            "starhaven_observatory",
            5, 5, 5,
            2, 0, 2,
            "T=astralweave:celestial_tile;I=astralweave:astral_ingot_block;S=astralweave:starwood_planks;A=minecraft:amethyst_block;G=minecraft:gold_block;C=astralweave:celestial_core;B=minecraft:beacon",
            "TTITT/TSSST/ISCSI/TSSST/TTITT",
            "I...I/..T../.TAT./..T../I...I",
            "I.A.I/...../A.G.A/...../I.A.I",
            "I...I/.TTT./.TGT./.TTT./I...I",
            "IIIII/IAAAI/IABAI/IAAAI/IIIII"),
    RESONANCE_ARRAY(
            "resonance_array",
            7, 3, 7,
            3, 0, 3,
            "T=astralweave:celestial_tile;A=minecraft:amethyst_block;C=astralweave:astral_condenser;I=astralweave:astral_ingot_block;G=minecraft:gold_block;R=minecraft:redstone_block;B=minecraft:beacon",
            "TTTTTTT/T.....T/T..A..T/T.ACA.T/T..A..T/T.....T/TTTTTTT",
            "......./...A.../..I.I../.A.G.A./..I.I../...A.../.......",
            "......./......./..R.R../...B.../..R.R../......./......."),
    STARWOOD_WAYGATE(
            "starwood_waygate",
            5, 6, 1,
            2, 0, 0,
            "L=astralweave:starwood_log;P=astralweave:starwood_planks;A=minecraft:amethyst_block;G=minecraft:gold_block;N=minecraft:lodestone",
            "LPNPL",
            "L.A.L",
            "L.A.L",
            "L.A.L",
            "L...L",
            "LLGLL");

    /** A single block in blueprint-local coordinates. */
    public record Entry(int x, int y, int z, String blockId) {
    }

    private final String id;
    private final int sizeX;
    private final int sizeY;
    private final int sizeZ;
    private final int anchorX;
    private final int anchorY;
    private final int anchorZ;
    private final Map<Character, String> palette;
    private final List<Entry> entries;
    private final String translationKey;

    Blueprint(
            String id,
            int sizeX,
            int sizeY,
            int sizeZ,
            int anchorX,
            int anchorY,
            int anchorZ,
            String paletteSpec,
            String... layers) {
        if (sizeX <= 0 || sizeY <= 0 || sizeZ <= 0) {
            throw new IllegalArgumentException("Blueprint dimensions must be positive: " + id);
        }
        if (anchorX < 0 || anchorX >= sizeX || anchorY < 0 || anchorY >= sizeY || anchorZ < 0 || anchorZ >= sizeZ) {
            throw new IllegalArgumentException("Blueprint anchor is outside " + id);
        }
        if (layers.length != sizeY) {
            throw new IllegalArgumentException("Blueprint " + id + " declares " + sizeY + " layers but supplied " + layers.length);
        }
        this.id = id;
        this.sizeX = sizeX;
        this.sizeY = sizeY;
        this.sizeZ = sizeZ;
        this.anchorX = anchorX;
        this.anchorY = anchorY;
        this.anchorZ = anchorZ;
        this.translationKey = "projection.astralweave." + id;

        Map<Character, String> parsedPalette = new LinkedHashMap<>();
        for (String pair : paletteSpec.split(";")) {
            String[] split = pair.split("=", 2);
            if (split.length != 2 || split[0].length() != 1) {
                throw new IllegalArgumentException("Malformed palette entry '" + pair + "' in blueprint " + id);
            }
            parsedPalette.put(split[0].charAt(0), split[1]);
        }
        this.palette = Collections.unmodifiableMap(parsedPalette);

        List<Entry> parsedEntries = new ArrayList<>();
        char anchorChar = '.';
        for (int y = 0; y < sizeY; y++) {
            String[] rows = layers[y].split("/", -1);
            if (rows.length != sizeZ) {
                throw new IllegalArgumentException("Blueprint " + id + " layer " + y + " declares " + sizeZ + " rows but supplied " + rows.length);
            }
            for (int z = 0; z < sizeZ; z++) {
                String row = rows[z];
                if (row.length() != sizeX) {
                    throw new IllegalArgumentException("Blueprint " + id + " row at y=" + y + ", z=" + z + " should have length " + sizeX + " but was '" + row + "'");
                }
                for (int x = 0; x < sizeX; x++) {
                    char symbol = row.charAt(x);
                    if (x == anchorX && y == anchorY && z == anchorZ) {
                        anchorChar = symbol;
                    }
                    if (symbol == '.') {
                        continue;
                    }
                    String blockId = parsedPalette.get(symbol);
                    if (blockId == null) {
                        throw new IllegalArgumentException("Unknown palette symbol '" + symbol + "' in blueprint " + id);
                    }
                    parsedEntries.add(new Entry(x, y, z, blockId));
                }
            }
        }
        if (anchorChar == '.') {
            throw new IllegalArgumentException("Anchor of blueprint " + id + " must be a solid palette block");
        }
        if (parsedEntries.isEmpty()) {
            throw new IllegalArgumentException("Blueprint " + id + " has no blocks");
        }
        this.entries = List.copyOf(parsedEntries);
    }

    public String id() {
        return this.id;
    }

    public String itemId() {
        return this.id + "_projector";
    }

    public String hologramId() {
        return this.id + "_hologram";
    }

    public String translationKey() {
        return this.translationKey;
    }

    public int sizeX() {
        return this.sizeX;
    }

    public int sizeY() {
        return this.sizeY;
    }

    public int sizeZ() {
        return this.sizeZ;
    }

    public int anchorX() {
        return this.anchorX;
    }

    public int anchorY() {
        return this.anchorY;
    }

    public int anchorZ() {
        return this.anchorZ;
    }

    public Map<Character, String> palette() {
        return this.palette;
    }

    public List<Entry> entries() {
        return this.entries;
    }

    /** Converts a blueprint-local entry to its world position for the clicked anchor block. */
    public BlockPos worldPos(BlockPos anchor, Entry entry) {
        return anchor.offset(entry.x() - this.anchorX, entry.y() - this.anchorY, entry.z() - this.anchorZ);
    }
}
