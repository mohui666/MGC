package emu.grasscutter.server.packet.send;

import emu.grasscutter.game.world.Position;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.BeginCameraSceneLookNotifyOuterClass.BeginCameraSceneLookNotify;
import java.util.*;
import lombok.*;

public final class PacketBeginCameraSceneLookNotify extends BasePacket {

    public PacketBeginCameraSceneLookNotify(CameraSceneLookNotify parameters) {
        super(PacketOpcodes.BeginCameraSceneLookNotify);

        // The 7.3 schema gives no reliable ordering for the two position fields or camera flags.
        this.setData(BeginCameraSceneLookNotify.newBuilder()
                .setDuration(parameters.duration)
                .setEntityId(parameters.entityId)
                .addAllOtherParams(parameters.otherParams)
                .setKeepRotTypeValue(parameters.keepRotType));
    }

    @Data
    @NoArgsConstructor
    public static class CameraSceneLookNotify {
        Position lookPos = new Position();
        Position followPos = new Position();
        float duration = 1.0f;
        boolean isAllowInput = false;
        boolean setFollowPos = false;
        boolean isScreenXY = false;
        boolean recoverKeepCurrent = true;
        boolean isForceWalk = false;
        boolean isForce = false;
        boolean isChangePlayMode = false;
        float screenY = 0.0f;
        float screenX = 0.0f;
        int entityId = 0;
        int keepRotType;
        float customRadius;
        int disableProtect;
        int blendType;
        float blendDuration;
        boolean absFollowPos;
        Collection<String> otherParams = new ArrayList<>(0);
    }
}
