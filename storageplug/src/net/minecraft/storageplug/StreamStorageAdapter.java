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

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.InputStream;
import java.util.Map;

import net.minecraft.src.NBTBase;
import net.minecraft.src.NBTTagCompound;
import net.minecraft.storageplug.StreamStorageProvider.ReadOperation;
import net.minecraft.storageplug.StreamStorageProvider.WriteOperation;

public final class StreamStorageAdapter
	implements StorageProvider
{
	private StreamStorageProvider provider;
	
	public StreamStorageAdapter(StreamStorageProvider provider)
	{
		this.provider = provider;
	}
	
	private void nbtToStream(DataTree dt, WriteOperation operation)
		throws Exception
	{
		try
		{
            dt.writeToStream(operation.getOutputStream());
			operation.commit();
		}
		finally
		{
			operation.close();
		}
	}
	
	private DataTree streamToNbt(ReadOperation operation)
		throws Exception
	{
		try
		{
			InputStream in = operation.getInputStream();
			if(in == null)
				return null;
			
			return new DataTree(in);
		}
		finally
		{
			operation.close();
		}
	}
	
	@Override
	public void writeDataTree(DataTree dt, Key key)
		throws Exception
	{
		nbtToStream(dt, provider.writeDataStream(key));
	}
	
	@Override
	public DataTree readDataTree(Key key)
		throws Exception
	{
		return streamToNbt(provider.readDataStream(key));
	}
	
	@Override
	public int nextUniqueID(String key)
		throws Exception
	{
		return provider.nextUniqueID(key);
	}

	@Override
	public void flush()
		throws Exception
	{
		provider.flush();		
	}

	@Override
	public void dispose()
		throws Exception
	{
		provider.dispose();
	}

	@Override
	public Iterable<? extends Key> iterKeys(Class keytype)
		throws Exception
	{
		return provider.iterKeys(keytype);
	}

	@Override
	public Map<String, Integer> readUniqueIDs()
		throws Exception
	{
		return provider.readUniqueIDs();
	}

	@Override
	public void writeUniqueIDs(Map<String, Integer> map)
		throws Exception
	{
		provider.writeUniqueIDs(map);
	}
}
