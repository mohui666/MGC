package emu.grasscutter.server.packet.send;

import static org.junit.jupiter.api.Assertions.*;

import com.google.protobuf.CodedInputStream;
import emu.grasscutter.ServerResourceFixture;
import emu.grasscutter.data.excels.GalleryData;
import emu.grasscutter.game.world.TestWorld.TestPlayer;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.scripts.ScriptGalleryManager;
import emu.grasscutter.utils.JsonUtils;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ServerResourceFixture.class)
final class PacketGalleryNativeWireTest {
    @Test
    void startFieldsMatchTheCurrentNativeParser() throws Exception {
        // Independent 7.3 field numbers in serialization order.
        var packet = new PacketGalleryStartNotify(19102, 1, 200, 1700, 123);
        assertEquals(7523, packet.getOpcode());
        var wire = CodedInputStream.newInstance(packet.getData());
        assertEquals(8, wire.readTag());
        assertEquals(200, wire.readUInt32());
        assertEquals(16, wire.readTag());
        assertEquals(19102, wire.readUInt32());
        assertEquals(64, wire.readTag());
        assertEquals(123, wire.readUInt32());
        assertEquals(80, wire.readTag());
        assertEquals(1, wire.readUInt32());
        assertEquals(104, wire.readTag());
        assertEquals(1700, wire.readUInt32());
        assertEquals(0, wire.readTag());
    }

    @Test
    void stopFieldsMatchTheCurrentNativeParser() throws Exception {
        var packet = new PacketGalleryStopNotify(19102, 3);
        assertEquals(PacketOpcodes.GalleryStopNotify, packet.getOpcode());
        assertEquals(20875, packet.getOpcode());
        var wire = CodedInputStream.newInstance(packet.getData());
        assertEquals(24, wire.readTag());
        assertEquals(3, wire.readUInt32());
        assertEquals(64, wire.readTag());
        assertEquals(19102, wire.readUInt32());
        assertEquals(0, wire.readTag());
    }

    @Test
    void activeSnapshotUsesTheNativeCommonGalleryFields() throws Exception {
        var player = new TestPlayer();
        player.setUid(123);
        var config = JsonUtils.decode("{\"id\":19102,\"duration\":1500}", GalleryData.class);
        var run = new ScriptGalleryManager.Run(config, player, 200, null, Set.of(), List.of());
        var packet = new PacketGetAllSceneGalleryInfoRsp(run);
        assertEquals(22122, packet.getOpcode());
        var response = CodedInputStream.newInstance(packet.getData());
        assertEquals(66, response.readTag());
        var gallery = CodedInputStream.newInstance(response.readByteArray());
        assertEquals(24, gallery.readTag());
        assertEquals(123, gallery.readUInt32());
        assertEquals(32, gallery.readTag());
        assertEquals(2, gallery.readUInt32());
        assertEquals(64, gallery.readTag());
        assertEquals(1700, gallery.readUInt32());
        assertEquals(96, gallery.readTag());
        assertEquals(1, gallery.readUInt32());
        assertEquals(112, gallery.readTag());
        assertEquals(200, gallery.readUInt32());
        assertEquals(120, gallery.readTag());
        assertEquals(19102, gallery.readUInt32());
        assertEquals(0, gallery.readTag());
        assertEquals(0, response.readTag());
    }

    @Test
    void noActiveGalleryKeepsTheEmptySuccessResponse() {
        assertArrayEquals(new byte[0], new PacketGetAllSceneGalleryInfoRsp(null).getData());
    }
}
