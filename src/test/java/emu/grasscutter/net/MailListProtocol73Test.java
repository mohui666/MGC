package emu.grasscutter.net;

import static org.junit.jupiter.api.Assertions.*;

import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.GetAllMailNotifyOuterClass.GetAllMailNotify;
import emu.grasscutter.net.proto.GetAllMailResultNotifyOuterClass.GetAllMailResultNotify;
import java.util.HexFormat;
import org.junit.jupiter.api.Test;

/** 7.3 mailbox wire fields from the upstream protocol snapshot. */
final class MailListProtocol73Test {
    @Test
    void mailboxRequestUsesSevenThreeMapping() throws Exception {
        assertEquals(28162, PacketOpcodes.GetAllMailNotify);
        assertEquals(6091, PacketOpcodes.GetAllMailResultNotify);
        assertTrue(GetAllMailNotify.parseFrom(HexFormat.of().parseHex("4001")).getIsCollected());
    }

    @Test
    void pageIndexAndTotalCountKeepTheirDistinctClientMeanings() throws Exception {
        // transaction=t, total_page_count=3 (tag 0x20), page_index=2 (tag 0x10).
        var wire = HexFormat.of().parseHex("10022003320174");
        var page = GetAllMailResultNotify.parseFrom(wire);
        assertEquals("t", page.getTransaction());
        assertEquals(3, page.getTotalPageCount());
        assertEquals(2, page.getPageIndex());
        assertArrayEquals(wire, page.toByteArray());
    }

    @Test
    void emptyInboxAndGiftBoxStillSendACompleteFirstPage() {
        for (boolean gifts : new boolean[] {false, true}) {
            var page = GetAllMailResultNotify.newBuilder()
                    .setTransaction("t")
                    .setIsCollected(gifts)
                    .setPageIndex(1)
                    .setTotalPageCount(1)
                    .build();
            assertArrayEquals(
                    HexFormat.of().parseHex(gifts ? "100118012001320174" : "10012001320174"),
                    page.toByteArray());
            assertEquals(0, page.getMailListCount());
        }
    }
}
