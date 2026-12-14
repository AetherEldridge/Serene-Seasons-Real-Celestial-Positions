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

package studio.mnohrato.realcelestialpositions.config;

import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;
import org.jetbrains.annotations.NotNull;
import studio.mnohrato.realcelestialpositions.SSRealCelestialPositions;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;

public final class ShaderPacksInstaller
{
	private static final String SOURCE_DIR = "§lE-LITE shaders 5.1 + SSRCP";
	
	public static void install( )
	throws IOException
	{
		Path targetRoot = FMLPaths.GAMEDIR.get( ).resolve( "shaderpacks" );
		Files.createDirectories( targetRoot );
		
		Path source = ModList.get( ).getModFileById( SSRealCelestialPositions.MOD_ID ).getFile( ).getSecureJar( ).getPrimaryPath( ).resolve( SOURCE_DIR );
		if( !Files.exists( source ) ) return;
		
		Path dest = targetRoot.resolve( source.getFileName( ).toString( ) );
		
		copyDirectory( source, dest );
	}
	
	private static void copyDirectory( Path source, Path dest )
	throws IOException
	{
		Files.walkFileTree(
			source, new SimpleFileVisitor<>( )
			{
				@NotNull
				@Override
				public FileVisitResult preVisitDirectory( @NotNull Path dir, @NotNull BasicFileAttributes attrs )
				throws IOException
				{
					Files.createDirectories( dest.resolve( source.relativize( dir ) ) );
					return FileVisitResult.CONTINUE;
				}
				
				@NotNull
				@Override
				public FileVisitResult visitFile( @NotNull Path file, @NotNull BasicFileAttributes attrs )
				throws IOException
				{
					Path out = dest.resolve( source.relativize( file ) );
					Files.createDirectories( out.getParent( ) );
					Files.copy( file, out, StandardCopyOption.REPLACE_EXISTING );
					return FileVisitResult.CONTINUE;
				}
			}
		);
	}
}