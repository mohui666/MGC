package emu.grasscutter.game.quest.content;

import static emu.grasscutter.game.quest.enums.QuestContent.*;

import emu.grasscutter.data.excels.quest.QuestData;
import emu.grasscutter.game.quest.*;
import java.util.Arrays;

@QuestValueContent(
        value = QUEST_CONTENT_ENTER_VEHICLE,
        aliases = {
            QUEST_CONTENT_LEAVE_VEHICLE,
            QUEST_CONTENT_ENTER_FEATURE_TAG_VEHICLE,
            QUEST_CONTENT_LEAVE_FEATURE_TAG_VEHICLE
        })
public class ContentEnterVehicle extends BaseContent {
    @Override
    public boolean execute(
            GameQuest quest, QuestData.QuestContentCondition condition, String paramStr, int... params) {
        return params.length > 0 && condition.getParam() != null && condition.getParam().length > 0
                && condition.getParam()[0] == params[0];
    }
}
