package cn.nukkit.level;

import cn.nukkit.Nukkit;
import cn.nukkit.Server;
import cn.nukkit.block.Block;
import cn.nukkit.block.BlockID;
import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntMaps;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import lombok.Data;
import lombok.extern.log4j.Log4j2;

import java.util.Arrays;

@Data
@Log4j2
public class BlockPalette {

    private final int protocol;
    private final QuickLookupTable legacyToRuntimeId = new QuickLookupTable(10346511);
    private final QuickLookupTable runtimeIdToLegacy = new QuickLookupTable(23959);
    private volatile boolean locked;

    public BlockPalette(int protocol) {
        this.protocol = protocol;
    }

    private static class QuickLookupTable {

        private QuickLookupTable(int prefill) {
            if (Server.getInstance().getPropertyBoolean("sc-palette-opt", false)) {
                array = fill(new int[prefill + 1], 0);
            } else {
                map = new Int2IntOpenHashMap();
                map.defaultReturnValue(-1);
            }
        }

        private int[] array;
        private Int2IntOpenHashMap map;

        private void clear() {
            array = null;

            if (map != null) {
                map.clear();
            }
        }

        private static int[] fill(int[] array, int start) {
            for (int i = start; i < array.length; i++) {
                array[i] = -1;
            }

            return array;
        }

        private void put(int k, int v) {
            if (k < 0) {
                throw new IllegalArgumentException();
            }

            if (map != null) {
                map.put(k, v);
                return;
            }

            if (array == null) {
                array = fill(new int[k + 1], 0);
            } else if (array.length <= k) {
                array = fill(Arrays.copyOf(array, k + 1), array.length);
            }

            array[k] = v;
        }

        private void putIfAbsent(int k, int v) {
            if (map != null) {
                map.putIfAbsent(k, v);
                return;
            }

            if (get(k) != -1) {
                return;
            }

            put(k, v);
        }

        private int get(int k) {
            if (map != null) {
                return map.get(k);
            }

            if (k < 0 || array == null || k >= array.length) {
                return -1;
            }

            return array[k];
        }

        private Int2IntMap toIntMap() {
            if (map != null) {
                return map;
            }

            Int2IntOpenHashMap map = new Int2IntOpenHashMap(array != null ? array.length : 0);
            map.defaultReturnValue(-1);

            if (array != null) {
                int k = 0;
                for (int v : array) {
                    if (v != -1) {
                        map.put(k, v);
                    }
                    k++;
                }
            }

            return map;
        }
    }

    public void clearStates() {
        this.locked = false;
        this.legacyToRuntimeId.clear();
        this.runtimeIdToLegacy.clear();
    }

    public void registerState(int blockId, int data, int runtimeId) {
        this.registerState(blockId, data, runtimeId, false);
    }

    public void registerState(int blockId, int data, int runtimeId, boolean replaceRuntimeMapping) {
        if (this.locked) {
            throw new IllegalStateException("Block palette is already locked!");
        }

        int legacyId = blockId << Block.DATA_BITS | data;
        this.legacyToRuntimeId.put(legacyId, runtimeId);

        if (replaceRuntimeMapping) {
            this.runtimeIdToLegacy.put(runtimeId, legacyId);
        } else {
            this.runtimeIdToLegacy.putIfAbsent(runtimeId, legacyId);
        }
    }

    public void lock() {
        this.locked = true;
    }

    public int getRuntimeId(int id, int meta) {
        int legacyId = id << Block.DATA_BITS | meta;
        int runtimeId = this.legacyToRuntimeId.get(legacyId);
        if (runtimeId == -1) {
            runtimeId = legacyToRuntimeId.get(id << Block.DATA_BITS);
            if (runtimeId == -1) {
                runtimeId = legacyToRuntimeId.get(BlockID.INFO_UPDATE << Block.DATA_BITS);
                if (Nukkit.DEBUG > 1) {
                    log.warn("({}) Missing block runtime id mappings for {}:{}", this.protocol, id, meta);
                }
            }
        }
        return runtimeId;
    }

    public int getRuntimeId(int legacyId) {
        int runtimeId = this.legacyToRuntimeId.get(legacyId);
        if (runtimeId == -1) {
            if (Nukkit.DEBUG > 1) {
                log.warn("({}) Missing block runtime id mappings for {}", this.protocol, legacyId);
            }
            return legacyToRuntimeId.get(BlockID.INFO_UPDATE << Block.DATA_BITS);
        }
        return runtimeId;
    }

    public int getLegacyFullId(int runtimeId) {
        return this.runtimeIdToLegacy.get(runtimeId);
    }

    public Int2IntMap getLegacyToRuntimeIdMap() {
        return Int2IntMaps.unmodifiable(this.legacyToRuntimeId.toIntMap());
    }
}
