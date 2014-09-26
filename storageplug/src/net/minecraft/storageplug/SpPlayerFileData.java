//This file is a part of StoragePlug for Minecraft.
//http://code.google.com/p/minecraft-storageplug/
//StoragePlug is Copyright (C) 2011 Christopher Smith
//Released under the MIT license:
//
//Permission is hereby granted, free of charge, to any person obtaining a copy
//of this software and associated documentation files (the "Software"), to deal
//in the Software without restriction, including without limitation the rights 
//to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
//copies of the Software, and to permit persons to whom the Software is
//furnished to do so, subject to the following conditions:
//
//The above copyright notice and this permission notice shall be included in
//all copies or substantial portions of the Software.
//
//THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
//IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
//FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
//AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
//LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING
//FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER
//DEALINGS IN THE SOFTWARE.
//
//Related to Minecraft Copyright (C) 2009-2011 Mojang http://www.minecraft.net/

package net.minecraft.storageplug;

import net.minecraft.src.EntityPlayer;
import net.minecraft.src.IPlayerFileData;
import net.minecraft.src.NBTTagCompound;
import net.minecraft.src.SaveOldDir;

public class SpPlayerFileData
	implements IPlayerFileData
{
	final SaveOldDir sod;

	public SpPlayerFileData(SaveOldDir saveOldDir)
	{
		sod = saveOldDir;
	}

	@Override
	public void writePlayerData(EntityPlayer player)
	{
        NBTTagCompound nbt = new NBTTagCompound();
        player.writeToNBT(nbt);
		
		try
		{
			sod.provider.writeDataTree(new DataTree(nbt), new Key.Player(player.username));
		} catch(Exception e)
		{
			SaveOldDir.logger.warning((new StringBuilder()).append("Failed to save player data for ").append(player.username).toString());
			e.printStackTrace();
		}
	}

	@Override
	public void readPlayerData(EntityPlayer player)
	{
		try
		{
			NBTTagCompound nbt = sod.provider.readDataTree(new Key.Player(player.username)).asNbtCompound();
			if(nbt == null)
				return;
            player.readFromNBT(nbt);
		} catch(Exception e)
		{
			SaveOldDir.logger.warning((new StringBuilder()).append("Failed to load player data for ").append(player.username).toString());
			e.printStackTrace();
		}
	}
}