package emu.grasscutter.net;

import static org.junit.jupiter.api.Assertions.*;

import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.GetAllMailNotifyOuterClass.GetAllMailNotify;
import emu.grasscutter.net.proto.GetAllMailResultNotifyOuterClass.GetAllMailResultNotify;
import java.util.HexFormat;
import org.junit.jupiter.api.Test;

/** 7.2 mailbox wire fields recovered from the installed client's reader and consumer. */
final class MailListProtocol72Test {
    @Test
    void mailboxRequestUsesSevenTwoMapping() throws Exception {
        assertEquals(8992, PacketOpcodes.GetAllMailNotify);
        assertEquals(1293, PacketOpcodes.GetAllMailResultNotify);
        assertTrue(GetAllMailNotify.parseFrom(HexFormat.of().parseHex("0801")).getIsCollected());
    }

    @Test
    void pageIndexAndTotalCountKeepTheirDistinctClientMeanings() throws Exception {
        // transaction=t, total_page_count=3 (tag 0x20), page_index=2 (tag 0x70).
        var wire = HexFormat.of().parseHex("12017420037002");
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
                    HexFormat.of().parseHex(gifts ? "120174200160017001" : "12017420017001"),
                    page.toByteArray());
            assertEquals(0, page.getMailListCount());
        }
    }
}
