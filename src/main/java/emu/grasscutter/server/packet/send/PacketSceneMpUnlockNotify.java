package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.SceneMpUnlockNotify._SceneMpUnlockNotify;
import java.util.Collection;

public final class PacketSceneMpUnlockNotify extends BasePacket {
    public PacketSceneMpUnlockNotify(Collection<Integer> sceneIds) {
        super(PacketOpcodes._SceneMpUnlockNotify);
        setData(_SceneMpUnlockNotify.newBuilder().addAllUnlockedSceneIdList(sceneIds));
    }
}
