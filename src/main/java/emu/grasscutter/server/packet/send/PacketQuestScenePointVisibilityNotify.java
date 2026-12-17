package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.ScenePointUnlockNotifyOuterClass.ScenePointUnlockNotify;

public final class PacketQuestScenePointVisibilityNotify extends BasePacket {
    public PacketQuestScenePointVisibilityNotify(int sceneId, Iterable<Integer> points, boolean visible) {
        super(PacketOpcodes.ScenePointUnlockNotify);
        var proto = ScenePointUnlockNotify.newBuilder().setSceneId(sceneId);
        if (visible) proto.addAllUnhidePointList(points);
        else proto.addAllHidePointList(points);
        setData(proto);
    }
}
