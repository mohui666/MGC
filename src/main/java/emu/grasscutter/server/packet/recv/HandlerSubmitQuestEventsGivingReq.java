package emu.grasscutter.server.packet.recv;

import emu.grasscutter.game.quest.evidence.QuestEvidenceService;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.SubmitQuestEventsGivingReq._SubmitQuestEventsGivingReq;
import emu.grasscutter.net.proto.SubmitQuestEventsGivingRsp._SubmitQuestEventsGivingRsp;
import emu.grasscutter.server.game.GameSession;

@Opcodes(PacketOpcodes._SubmitQuestEventsGivingReq)
public final class HandlerSubmitQuestEventsGivingReq extends PacketHandler {
    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var request = _SubmitQuestEventsGivingReq.parseFrom(payload);
        int result = QuestEvidenceService.submit(session.getPlayer(), request.getQuestEventsGivingId(), request.getQuestEventsItemId());
        var response = new BasePacket(PacketOpcodes._SubmitQuestEventsGivingRsp);
        response.setData(_SubmitQuestEventsGivingRsp.newBuilder().setQuestEventsGivingId(request.getQuestEventsGivingId())
                .setQuestEventsItemId(request.getQuestEventsItemId()).setRetcode(result));
        session.send(response);
    }
}
