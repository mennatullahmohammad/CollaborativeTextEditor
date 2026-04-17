import java.util.List;

public class Main {
    public static void main(String[] args) {
        CharCRDT crdt = new CharCRDT();
        String root = crdt.root.id;
        crdt.Insert(1, root, 'A');
        List<CharNode> ordered = crdt.getOrderedChars();
        String ANodeId = ordered.getFirst().id;
        crdt.Insert(1, ANodeId, 'B');
        ordered = crdt.getOrderedChars();

        System.out.println(crdt.buildText());
        crdt.setDelete(ANodeId, true);
        System.out.println(crdt.buildText());

        crdt.Insert(1, ordered.get(1).id, 'C');
        crdt.Insert(2, ordered.get(1).id, 'D');
        System.out.println(crdt.buildText());

        BlockCRDT doc = new BlockCRDT();
        String blockRoot = doc.root.ID;

        doc.Insert(1, blockRoot);
        doc.Insert(2, blockRoot);
        doc.Insert(3, blockRoot);

        doc.getOrderedBlocks().getFirst().content.appendText(1, "Hello");
        System.out.println(doc.getText());

        String blockId = doc.getOrderedBlocks().getFirst().ID;
        doc.Delete(blockId);

        System.out.println(doc.getOrderedBlocks().size()); // should be 0
        System.out.println(doc.getText());

        doc.getOrderedBlocks().get(0).content.appendText(1, "Line one");
        doc.getOrderedBlocks().get(1).content.appendText(1, "Line two");

        System.out.println(doc.getText());

        BlockCRDT user1 = new BlockCRDT();
        BlockCRDT user2 = new BlockCRDT();

        // User 1 creates two blocks — capture their timestamps
        user1.Insert(1, user1.root.ID);
        user1.Insert(2, user1.root.ID);

        List<BlockNode> u1Blocks = user1.getOrderedBlocks();
        long ts0 = u1Blocks.get(0).timestamp;
        long ts1 = u1Blocks.get(1).timestamp;
        int uid0 = u1Blocks.get(0).UID;
        int uid1 = u1Blocks.get(1).UID;

        // User 2 receives same operations with original timestamps, in reverse order
        user2.InsertWithTimestamp(uid1, user2.root.ID, ts1);
        user2.InsertWithTimestamp(uid0, user2.root.ID, ts0);

        List<BlockNode> u2Blocks = user2.getOrderedBlocks();

        System.out.println(u1Blocks.get(0).UID == u2Blocks.get(0).UID); // true
        System.out.println(u1Blocks.get(1).UID == u2Blocks.get(1).UID); // true
        System.out.println(u1Blocks.size() == u2Blocks.size());          // true
    }
}