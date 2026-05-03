package com.editor.model;

import java.util.ArrayDeque;
import java.util.Deque;

public class UndoManager {
    private static final int HISTORY_LIMIT=50;
    private record Entry(OperationMessage undoOp,OperationMessage redoOp){
    }

    private final Deque<Entry> undo=new ArrayDeque<>();
    private final Deque<Entry> redo=new ArrayDeque<>();

    public void record(OperationMessage undoOp, OperationMessage redoOp){
        undo.push(new Entry(undoOp, redoOp));
        redo.clear();

        while(undo.size()>HISTORY_LIMIT){
            ((ArrayDeque<Entry>)undo).removeLast();
        }
    }

    public OperationMessage undo(){
        if(undo.isEmpty()) return null;
        Entry undid=undo.pop();
        redo.push(undid);
        return undid.undoOp();
    }

    public OperationMessage redo(){
        if(redo.isEmpty()) return null;
        Entry redid=redo.pop();
        undo.push(redid);
        return redid.redoOp();
    }

    public boolean canUndo(){return !undo.isEmpty();}
    public boolean canRedo(){return !redo.isEmpty();}

    public void clear(){
        undo.clear();
        redo.clear();
    }
}
