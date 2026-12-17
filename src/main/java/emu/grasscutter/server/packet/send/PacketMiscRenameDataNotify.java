package emu.grasscutter.server.packet.send;

import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.rename.QuestMiscRenameCatalog;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.MiscRenameDataNotify._MiscRenameDataNotify;
import emu.grasscutter.net.proto.MiscRenameData._MiscRenameData;
import emu.grasscutter.net.proto.MiscRenameInfo._MiscRenameInfo;

public final class PacketMiscRenameDataNotify extends BasePacket {
    public PacketMiscRenameDataNotify(Player player) {
        super(PacketOpcodes._MiscRenameDataNotify);
        var data = _MiscRenameData.newBuilder();
        player.getQuestMiscRenames().getNames().entrySet().stream().sorted(java.util.Map.Entry.comparingByKey())
                .filter(entry -> QuestMiscRenameCatalog.byId(entry.getKey()) != null).forEach(entry ->
                        data.addMiscRenameInfoList(_MiscRenameInfo.newBuilder().setRenameId(entry.getKey()).setName(entry.getValue())));
        setData(_MiscRenameDataNotify.newBuilder().setMiscRenameData(data));
    }
}
