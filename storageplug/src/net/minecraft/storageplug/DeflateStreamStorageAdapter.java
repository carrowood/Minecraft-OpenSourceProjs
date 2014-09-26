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

import java.io.InputStream;
import java.io.OutputStream;
import java.util.Map;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;

public class DeflateStreamStorageAdapter
	implements StreamStorageProvider
{
	StreamStorageProvider next;
	
	public DeflateStreamStorageAdapter(StreamStorageProvider next)
	{
		this.next = next;
	}
	
	private static class DeflateReadOperation
		implements StreamStorageProvider.ReadOperation
	{
		final StreamStorageProvider.ReadOperation next;
		final InflaterInputStream stream;
		
		public DeflateReadOperation(StreamStorageProvider.ReadOperation next)
			throws Exception
		{
			this.next = next;
			
			InputStream nextstream = next.getInputStream();
			if(nextstream == null)
				this.stream = null;
			else
				this.stream = new InflaterInputStream(nextstream);
		}
		
		@Override
		public InputStream getInputStream()
		{
			return stream;
		}

		@Override
		public void close()
			throws Exception
		{
			next.close();
		}
	}
	
	public static class DeflateWriteOperation
		implements StreamStorageProvider.WriteOperation
	{
		final StreamStorageProvider.WriteOperation next;
		final DeflaterOutputStream stream;
		
		public DeflateWriteOperation(StreamStorageProvider.WriteOperation next)
			throws Exception
		{
			this.next = next;
			
			OutputStream nextstream = next.getOutputStream();
			if(nextstream == null)
				this.stream = null;
			else
				this.stream = new DeflaterOutputStream(nextstream);
		}
			
		@Override
		public OutputStream getOutputStream()
			throws Exception
		{
			return stream;
		}

		@Override
		public void commit()
			throws Exception
		{
			if(stream != null)
			{
				stream.finish();
				stream.flush();
			}
			next.commit();
		}

		@Override
		public void close()
			throws Exception
		{
			next.close();
		}
	}
	
        @Override
    public ReadOperation readDataStream(Key key)
        throws Exception
    {
        return new DeflateReadOperation(next.readDataStream(key));
    }
    
	@Override
	public WriteOperation writeDataStream(Key key)
		throws Exception
	{
		return new DeflateWriteOperation(next.writeDataStream(key));
	}
    
	@Override
	public void flush()
		throws Exception
	{
		next.flush();
	}
	@Override
	public void dispose()
		throws Exception
	{
		next.dispose();
	}
	@Override
	public Iterable<? extends Key> iterKeys(Class keytype)
		throws Exception
	{
		return next.iterKeys(keytype);
	}
	@Override
	public Map<String, Integer> readUniqueIDs()
		throws Exception
	{
		return next.readUniqueIDs();
	}
	@Override
	public void writeUniqueIDs(Map<String, Integer> map)
		throws Exception
	{
		next.writeUniqueIDs(map);
	}
    @Override
	public int nextUniqueID(String key)
		throws Exception
	{
		return next.nextUniqueID(key);
	}
}
