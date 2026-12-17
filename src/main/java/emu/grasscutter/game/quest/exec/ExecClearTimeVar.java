package emu.grasscutter.game.quest.exec;

import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.quest.GameQuest;
import emu.grasscutter.game.quest.QuestValueExec;
import emu.grasscutter.game.quest.enums.QuestExec;
import emu.grasscutter.game.quest.handlers.QuestExecHandler;

@QuestValueExec(QuestExec.QUEST_EXEC_CLEAR_TIME_VAR)
public class ExecClearTimeVar extends QuestExecHandler {
    @Override
    public boolean execute(GameQuest quest, QuestData.QuestExecParam condition, String... params) {
        if (params == null || params.length < 1 || params.length > 2) return false;
        int mainQuestId;
        int index;
        try {
            mainQuestId = Integer.parseInt(params[0]);
            // Some day-gated quest chains omit the default timer slot 0.
            index = params.length == 1 ? 0 : Integer.parseInt(params[1]);
        } catch (NumberFormatException invalidNumber) {
            return false;
        }
        if (mainQuestId <= 0 || index < 0) return false;

        var mainQuest = quest.getOwner().getQuestManager().getMainQuestById(mainQuestId);
        if (mainQuest == null) return false;
        var timers = mainQuest.getTimeVar();
        if (timers == null || index >= timers.length) return false;

        return mainQuest.clearTimeVar(index);
    }
}
