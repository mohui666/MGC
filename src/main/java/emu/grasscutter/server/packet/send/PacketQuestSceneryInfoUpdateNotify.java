package emu.grasscutter.server.packet.send;

import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.scenery.QuestSceneryRuntime;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.QuestSceneryInfoUpdateNotify._QuestSceneryInfoUpdateNotify;

public final class PacketQuestSceneryInfoUpdateNotify extends BasePacket {
    public PacketQuestSceneryInfoUpdateNotify(Player player) {
        super(PacketOpcodes._QuestSceneryInfoUpdateNotify);
        setData(_QuestSceneryInfoUpdateNotify.newBuilder().setInfo(QuestSceneryRuntime.toProto(player)));
    }
}
