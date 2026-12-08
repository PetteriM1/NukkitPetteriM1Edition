package cn.nukkit.network.protocol;

import cn.nukkit.utils.BinaryStream;
import lombok.ToString;

@ToString
public class PlaySoundPacket extends DataPacket {

    public static final byte NETWORK_ID = ProtocolInfo.PLAY_SOUND_PACKET;

    public String name;
    public int x;
    public int y;
    public int z;
    public float volume;
    public float pitch;
    public Long serverSoundHandle;
    public int loopCount; // Since 26.40
    /**
     * @since v2192
     */
    public boolean bypassListenerRangeCheck;
    /**
     * @since v2192
     */
    public Float playbackPositionSeconds;
    /**
     * @since v2259
     */
    public Float startDelaySeconds;
    /**
     * @since v2259
     */
    public Long attachEntityId;

    @Override
    public byte pid() {
        return NETWORK_ID;
    }

    @Override
    public void decode() {
        this.decodeUnsupported();
    }

    @Override
    public void encode() {
        this.reset();
        this.putString(this.name);
        this.putBlockVector3(protocol, this.x << 3, this.y << 3, this.z << 3);
        this.putLFloat(this.volume);
        this.putLFloat(this.pitch);

        if (protocol >= ProtocolInfo.v1_26_40) {
            this.putVarInt(this.loopCount);
        }

        if (protocol >= ProtocolInfo.v1_26_50_27) {
            this.putBoolean(this.bypassListenerRangeCheck);
        }

        if (protocol >= ProtocolInfo.v1_26_20_26) {
            this.putOptionalNull(this.serverSoundHandle, BinaryStream::putLLong);
        }

        if (protocol >= ProtocolInfo.v1_26_50_27) {
            this.putOptionalNull(this.playbackPositionSeconds, BinaryStream::putLFloat);
        }

        if (protocol >= ProtocolInfo.v1_26_70) {
            this.putOptionalNull(this.startDelaySeconds, BinaryStream::putLFloat);
        }

        if (protocol >= ProtocolInfo.v1_26_70) {
            this.putOptionalNull(this.attachEntityId, BinaryStream::putEntityRuntimeId);
        }
    }
}
