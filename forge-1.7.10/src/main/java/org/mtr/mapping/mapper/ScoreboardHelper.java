package org.mtr.mapping.mapper;

import net.minecraft.scoreboard.ScoreObjective;
import org.mtr.mapping.holder.Scoreboard;
import org.mtr.mapping.holder.ScoreboardCriterion;
import org.mtr.mapping.holder.ScoreboardCriterionRenderType;
import org.mtr.mapping.holder.ScoreboardObjective;
import org.mtr.mapping.holder.Text;
import org.mtr.mapping.tool.DummyClass;

import javax.annotation.Nullable;

public final class ScoreboardHelper extends DummyClass {

	private static final int MAX_DISPLAY_NAME_LENGTH = 32;

	public static ScoreboardObjective addObjective(Scoreboard scoreboard, String name, ScoreboardCriterion scoreboardCriterion, Text displayName, ScoreboardCriterionRenderType renderType) {
		final ScoreObjective scoreObjective = scoreboard.data.addScoreObjective(name, scoreboardCriterion.data);
		final String displayNameString = displayName.getString();
		scoreObjective.setDisplayName(displayNameString.substring(0, Math.min(MAX_DISPLAY_NAME_LENGTH, displayNameString.length())));
		return new ScoreboardObjective(scoreObjective);
	}

	@Nullable
	public static ScoreboardObjective getScoreboardObjective(Scoreboard scoreboard, String name) {
		final ScoreObjective scoreObjective = scoreboard.data.getObjective(name);
		return scoreObjective == null ? null : new ScoreboardObjective(scoreObjective);
	}

	public static int getPlayerScore(Scoreboard scoreboard, String player, ScoreboardObjective scoreboardObjective) {
		return scoreboard.data.func_96529_a(player, scoreboardObjective.data).getScorePoints();
	}

	public static void setPlayerScore(Scoreboard scoreboard, String player, ScoreboardObjective scoreboardObjective, int score) {
		scoreboard.data.func_96529_a(player, scoreboardObjective.data).setScorePoints(score);
	}

	public static void incrementPlayerScore(Scoreboard scoreboard, String player, ScoreboardObjective scoreboardObjective, int amount) {
		scoreboard.data.func_96529_a(player, scoreboardObjective.data).increseScore(amount);
	}
}
