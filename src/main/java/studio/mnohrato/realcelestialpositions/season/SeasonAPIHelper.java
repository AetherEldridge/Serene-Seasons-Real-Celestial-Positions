/*
 * Copyright (C) 2026 Aether Eldridge <https://github.com/AetherEldridge>
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package studio.mnohrato.realcelestialpositions.season;

import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import sereneseasons.api.season.ISeasonState;
import sereneseasons.api.season.Season;
import sereneseasons.api.season.SeasonHelper;

public class SeasonAPIHelper
{
	/// #### 从春分开始的一年的进度
	///
	/// 为 0\~1 的整数
	///
	/// @param level 玩家世界
	/// @return 一年的进度，0 为 6:00:00，0.5 为 18:00:00， 0.99 为 5:45:36
	public static double getTimeInYear( Level level )
	{
		ISeasonState state = SeasonHelper.getSeasonState( level );
		return ( double )state.getSeasonCycleTicks( ) / state.getCycleDuration( );
	}
	
	/// #### 从早晨六时开始的一天的进度
	///
	/// 为 0\~1 的整数
	///
	/// @param level 玩家世界
	/// @return 一天的进度，0 为 6:00:00，0.5 为 18:00:00， 0.99 为 5:45:36（29:45:36）
	public static double getTimeInDay( Level level )
	{
		ISeasonState state = SeasonHelper.getSeasonState( level );
		double daytime = state.getCycleDuration( ) % state.getDayDuration( );
		return daytime / state.getDayDuration( );
	}
	
	public record Durations( int cycle, int season, int subSeason, int day )
	{
		@NotNull
		public static Durations get( Level level )
		{
			ISeasonState state = SeasonHelper.getSeasonState( level );
			return new Durations( state.getCycleDuration( ), state.getSeasonDuration( ), state.getSubSeasonDuration( ), state.getDayDuration( ) );
		}
	}
	
	public record Current( int cycleTicks, int day, Season.SubSeason subSeason, Season season, Season.TropicalSeason tropicalSeason )
	{
		@NotNull
		public static Current get( Level level )
		{
			ISeasonState state = SeasonHelper.getSeasonState( level );
			return new Current( state.getSeasonCycleTicks( ), state.getDay( ), state.getSubSeason( ), state.getSeason( ), state.getTropicalSeason( ) );
		}
	}
}
