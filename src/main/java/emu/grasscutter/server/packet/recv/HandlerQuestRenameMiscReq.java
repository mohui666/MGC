package emu.grasscutter.server.packet.recv;

import emu.grasscutter.game.quest.rename.QuestMiscRenameService;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.QuestRenameMiscReq._QuestRenameMiscReq;
import emu.grasscutter.net.proto.QuestRenameMiscRsp._QuestRenameMiscRsp;
import emu.grasscutter.server.game.GameSession;

@Opcodes(PacketOpcodes._QuestRenameMiscReq)
public final class HandlerQuestRenameMiscReq extends PacketHandler {
    @Override public void handle(GameSession session,byte[] header,byte[] payload) throws Exception {
        var request = _QuestRenameMiscReq.parseFrom(payload); var info = request.getMiscRenameInfo();
        int result = QuestMiscRenameService.questRename(session.getPlayer(),info.getRenameId(),info.getName(),request.getCIJMBJBJAPO());
        var response = new BasePacket(PacketOpcodes._QuestRenameMiscRsp);
        response.setData(_QuestRenameMiscRsp.newBuilder().setName(info.getName()).setRenameId(info.getRenameId())
                .setCIJMBJBJAPO(request.getCIJMBJBJAPO()).setRetcode(result));
        session.send(response);
    }
}
