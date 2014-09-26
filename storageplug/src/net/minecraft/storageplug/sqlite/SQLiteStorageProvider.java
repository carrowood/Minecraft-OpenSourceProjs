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

package net.minecraft.storageplug.sqlite;

import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.LinkedBlockingDeque;

import net.minecraft.storageplug.Key;
import org.w3c.dom.Element;

import com.almworks.sqlite4java.SQLite;
import com.almworks.sqlite4java.SQLiteConnection;
import com.almworks.sqlite4java.SQLiteConstants;
import com.almworks.sqlite4java.SQLiteException;
import com.almworks.sqlite4java.SQLiteStatement;

import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.storageplug.DeflateStreamStorageAdapter;
import net.minecraft.storageplug.StorageProvider;
import net.minecraft.storageplug.StreamStorageAdapter;
import net.minecraft.storageplug.StreamStorageProvider;

public class SQLiteStorageProvider
	implements StreamStorageProvider
{
	private static class Link
	{
		public final SQLiteConnection conn;
		
		public final SQLiteStatement readWorldInfo;
		public final SQLiteStatement writeWorldInfo;
		public final SQLiteStatement readItemData;
		public final SQLiteStatement writeItemData;
		public final SQLiteStatement readChunk;
		public final SQLiteStatement writeChunk;
		public final SQLiteStatement readPlayer;
		public final SQLiteStatement writePlayer;
		
		public Link(File f) throws Exception
		{
			conn = new SQLiteConnection(f);
			
			conn.openV2(
				SQLiteConstants.SQLITE_OPEN_CREATE |
				//SQLiteConstants.SQLITE_OPEN_FULLMUTEX |
				SQLiteConstants.SQLITE_OPEN_READWRITE |
				SQLiteConstants.SQLITE_OPEN_SHAREDCACHE);
                        
                        conn.exec("PRAGMA journal_mode=TRUNCATE;");
                        conn.exec("PRAGMA synchronous=NORMAL;");
			
			readWorldInfo = conn.prepare("SELECT nbt FROM world");
			writeWorldInfo = conn.prepare("INSERT OR REPLACE INTO world(key, nbt) VALUES(0, ?)");
			readItemData = conn.prepare("SELECT nbt FROM itemdata WHERE name = ?");
			writeItemData = conn.prepare("INSERT OR REPLACE INTO itemdata(nbt, name) VALUES(?,?)");
			readChunk = conn.prepare("SELECT nbt FROM chunk WHERE dim = ? AND x = ? AND z = ?");
			writeChunk = conn.prepare("INSERT OR REPLACE INTO chunk(nbt, dim, x, z) VALUES(?,?,?,?)");
			readPlayer = conn.prepare("SELECT nbt FROM player WHERE name = ?");
			writePlayer = conn.prepare("INSERT OR REPLACE INTO player(nbt, name) VALUES(?,?)");
		}
		
		public void dispose()
		{
			readWorldInfo.dispose();
			writeWorldInfo.dispose();
			readItemData.dispose();
			writeItemData.dispose();
			readChunk.dispose();
			writeChunk.dispose();
			readPlayer.dispose();
			writePlayer.dispose();
		}
	}
	
	final LinkedBlockingDeque pool;
    AtomicInteger poolused = new AtomicInteger(0);
    int poolused_watermark;
        
    Link getLink()
        throws Exception
    {
        poolused.incrementAndGet();
        int poolused_cap = poolused.get();
        if(poolused_cap > poolused_watermark)
        {
            //System.out.println("StoragePlug SQLite: New connection watermark " + poolused_cap);
            poolused_watermark = poolused_cap;
        }
        return (Link)pool.takeFirst();
    }

    void returnLink(Link link)
        throws Exception
    {
        poolused.decrementAndGet();
        pool.putFirst(link);
    }
	
	public SQLiteStorageProvider(File dir)
		throws Exception
	{		
		dir.mkdirs();
		File f = new File(dir, "world.sqlite");
		boolean already_exists = f.isFile();
		SQLite.setSharedCache(true);
				
		SQLiteConnection conn = new SQLiteConnection(f);
		
		try
		{		
			conn.openV2(
				SQLiteConstants.SQLITE_OPEN_CREATE |
				SQLiteConstants.SQLITE_OPEN_READWRITE |
				SQLiteConstants.SQLITE_OPEN_SHAREDCACHE);

			if(!already_exists)
				CreateTables(conn);
			else
			{
				// check to see if this is a supported version
				SQLiteStatement get_version = conn.prepare("SELECT version FROM dbinfo");
				try
				{
					get_version.step();
					int version = get_version.columnInt(0);
					if(version != 1000)
						throw new RuntimeException("Invalid Minecraft SQLite database version. Expected 1000, got " + version + ". Update StoragePlug SQLite to latest version.");
				} finally
				{
					get_version.dispose();
				}
			}
		}
		finally
		{
			conn.dispose();
		}
		
		pool = new LinkedBlockingDeque<Link>();
		
		//int poolsize = Math.max(4, Runtime.getRuntime().availableProcessors());
        int poolsize = 1;
		
		for(int i = 0; i < poolsize; i++)
			pool.putFirst(new Link(f));
	}
	
	public static StorageProvider createInstance(File storagedir, Element config)
        throws Exception
	{
		return new StreamStorageAdapter(new DeflateStreamStorageAdapter(new SQLiteStorageProvider(storagedir)));
	}

	private void CreateTables(SQLiteConnection conn)
		throws SQLiteException
	{
		conn.exec(
			"CREATE TABLE world" +
			"(" +
			"	key INTEGER PRIMARY KEY," +				
			"	nbt NONE" +
			")");
		
		conn.exec(
			"CREATE TABLE player" +
			"(" +
			"	name TEXT PRIMARY KEY," +
			"	nbt NONE" +
			")");
		
		conn.exec(
			"CREATE TABLE chunk" +
			"(" +
			"	dim INTEGER," +
			"	x INTEGER," +
			"	z INTEGER," +
			"	nbt NONE," +
			"	PRIMARY KEY(dim, x, z)" +
			")");
		
		conn.exec(
			"CREATE TABLE itemdata" +
			"(" +
			"	name TEXT PRIMARY KEY," +
			"	nbt NONE" +
			")");
		
		conn.exec(
			"CREATE TABLE uniqueid" +
			"(" +
			"	name TEXT PRIMARY KEY," +
			"	lastval INTEGER" +
			")");
		
		conn.exec(
			"CREATE TABLE dbinfo" +
			"(" +
			"	created_time INTEGER," +
			"	opened_time INTEGER," +
			"	version INTEGER" +
			")");

		//insert starting dbinfo values
		SQLiteStatement init_dbinfo = conn.prepare("INSERT INTO dbinfo VALUES (?, ?, ?)");
		try
		{
			init_dbinfo.bind(1, (new Date()).getTime());
			init_dbinfo.bind(2, (new Date()).getTime());
			init_dbinfo.bind(3, 1000);
			init_dbinfo.stepThrough();
		} finally
		{
			init_dbinfo.dispose();
		}
	}
	
	private class SQLiteReadOperation
		implements StreamStorageProvider.ReadOperation
	{
		final Link link;
		final SQLiteStatement stmt;
		final InputStream stream;
		
		public SQLiteReadOperation(Link link, SQLiteStatement stmt) throws Exception
		{
			this.link = link;
			this.stmt = stmt;
			if(stmt.step())
				this.stream = stmt.columnStream(0);
			else
				this.stream = null;
		}
		
		@Override
		public InputStream getInputStream()
			throws Exception
		{
			return stream;
		}

		@Override
		public void close()
			throws Exception
		{
			//put data link back into pool
			stmt.reset();
			returnLink(link);
		}	
	}
	
	private class SQLiteWriteOperation
		implements StreamStorageProvider.WriteOperation
	{
		final Link link;
		final SQLiteStatement stmt;
		final OutputStream stream;
		
		public SQLiteWriteOperation(Link link, SQLiteStatement stmt) throws Exception
		{
			this.link = link;
			this.stmt = stmt;
			stream = stmt.bindStream(1);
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
			stream.flush();
			stream.close();
			stmt.stepThrough();
		}

		@Override
		public void close()
			throws Exception
		{
			//put data link back into pool
			stmt.reset();
			returnLink(link);
		}
	}

    @Override
    public ReadOperation readDataStream(Key key)
        throws Exception
    {
        Link link = getLink();
        
        if(key instanceof Key.WorldInfo)
        {
    		return new SQLiteReadOperation(link, link.readWorldInfo);
        }
        else if(key instanceof Key.Player)
        {
            Key.Player key2 = (Key.Player)key;
            
            link.readItemData.bind(1, key2.name);
            return new SQLiteReadOperation(link, link.readPlayer);
        }
        else if(key instanceof Key.ItemData)
        {
            Key.ItemData key2 = (Key.ItemData)key;

            link.readItemData.bind(1, key2.name);
            return new SQLiteReadOperation(link, link.readItemData);   
        }
        else if(key instanceof Key.Chunk)
        {
            Key.Chunk key2 = (Key.Chunk)key;
            
            link.readChunk
                .bind(1, key2.dimension)
                .bind(2, key2.x)
                .bind(3, key2.z);

            return new SQLiteReadOperation(link, link.readChunk);
        }
        
        returnLink(link);
        return null;
    }
	
    @Override
    public WriteOperation writeDataStream(Key key)
        throws Exception
    {
        Link link = getLink();
        
        if(key instanceof Key.WorldInfo)
        {
    		return new SQLiteWriteOperation(link, link.writeWorldInfo);
        }
        else if(key instanceof Key.Player)
        {
            Key.Player key2 = (Key.Player)key;
            
            link.writeItemData.bind(2, key2.name);
            return new SQLiteWriteOperation(link, link.writePlayer);
        }
        else if(key instanceof Key.ItemData)
        {
            Key.ItemData key2 = (Key.ItemData)key;

            link.writeItemData.bind(2, key2.name);
            return new SQLiteWriteOperation(link, link.writeItemData);
        }
        else if(key instanceof Key.Chunk)
        {
            Key.Chunk key2 = (Key.Chunk)key;
            
            link.writeChunk
                .bind(2, key2.dimension)
                .bind(3, key2.x)
                .bind(4, key2.z);

            return new SQLiteWriteOperation(link, link.writeChunk);
        }
        
        returnLink(link);
        return null;
    }

	@Override
	public void flush()
	{
		//no interface to flush, do nothing
	}

	@Override
	public void dispose()
	{
		ArrayList<Link> links = new ArrayList<Link>();
		pool.drainTo(links);
		
		for(Link l : links)
			l.dispose();
	}

	@Override
	synchronized public int nextUniqueID(String key)
		throws Exception
	{
		Link link = getLink();
		SQLiteConnection conn = link.conn;
		
		//this really should all be in one transaction
		SQLiteStatement stmt = null;
		
		try
		{
			stmt = conn.prepare("SELECT lastval FROM uniqueid WHERE name = ?");
			stmt.bind(1, key);
			
			if(stmt.step())
			{
				int value = stmt.columnInt(0) + 1;
				
				stmt.dispose();
				stmt = null;
				
				stmt = conn.prepare("UPDATE uniqueid SET lastval = ? WHERE name = ?");
				
				stmt.bind(1, value + 1);
				stmt.bind(2, key);
				
				stmt.stepThrough();
				
				System.out.println("Inc newid " + value);
				return value;
			}
			else
			{
				stmt.dispose();
				stmt = null;
				
				stmt = conn.prepare("INSERT INTO uniqueid VALUES(?, ?)");
				
				stmt.bind(1, key);
				stmt.bind(2, 0); //start at 0
				
				stmt.stepThrough();
								
				System.out.println("First newid 0");
				return 0;
			}
		}
		finally
		{
			if(stmt != null)
				stmt.dispose();
			
			returnLink(link);
		}	
	}
    
    @Override
    public Iterable<? extends Key> iterKeys(Class keytype)
        throws Exception
    {
        Link link = getLink();
        SQLiteConnection conn = link.conn;
        SQLiteStatement stmt = null;
        
        try
        {
            if(keytype.equals(Key.WorldInfo.class))
            {
                List<Key.WorldInfo> list = new ArrayList<Key.WorldInfo>(1);
                list.add(new Key.WorldInfo());
                return list;
            }
            else if (keytype.equals(Key.Player.class))
            {
                List<Key.Player> list = new ArrayList<Key.Player>(1);

                stmt = conn.prepare("SELECT name FROM player");

                while(stmt.step())
                    list.add(new Key.Player(stmt.columnString(0)));

                return list;
            }
            else if (keytype.equals(Key.ItemData.class))
            {
                List<Key.ItemData> list = new ArrayList<Key.ItemData>(1);

                try
                {
                    stmt = conn.prepare("SELECT name FROM itemdata");

                    while(stmt.step())
                        list.add(new Key.ItemData(stmt.columnString(0)));
                }
                finally
                {
                    if(stmt != null)
                        stmt.dispose();

                    returnLink(link);
                }

                return list;
            }
            else if (keytype.equals(Key.Chunk.class))
            {
                List<Key.Chunk> list = new ArrayList<Key.Chunk>(1);

                stmt = conn.prepare("SELECT dim, x, z FROM chunk");

                while(stmt.step())
                    list.add(new Key.Chunk(stmt.columnInt(0), stmt.columnInt(1), stmt.columnInt(2)));

                return list;
            }
        }
        finally
        {
            if(stmt != null)
                stmt.dispose();

            returnLink(link);
        }

        return null;
    }

	@Override
	public Map<String, Integer> readUniqueIDs()
		throws Exception
	{
		Link link = getLink();
		SQLiteConnection conn = link.conn;
		SQLiteStatement stmt = null;
		HashMap<String, Integer> map = new HashMap<String, Integer>(64);
		
		try
		{
			stmt = conn.prepare("SELECT name, lastval FROM uniqueid");
		
			while(stmt.step())
				map.put(stmt.columnString(0), stmt.columnInt(1));
		}
		finally
		{
			if(stmt != null)
				stmt.dispose();
			
			returnLink(link);
		}
		
		return map;
	}

	@Override
	public void writeUniqueIDs(Map<String, Integer> map)
		throws Exception
	{
		Link link = getLink();
		SQLiteConnection conn = link.conn;
		SQLiteStatement stmt = null;
		
		try
		{		
			stmt = conn.prepare("INSERT OR REPLACE INTO uniqueid(name, lastval) VALUES(?,?)");
		
			for(Entry<String, Integer> i : map.entrySet())
			{
				stmt.bind(1, i.getKey());
				stmt.bind(2, i.getValue());
				
				stmt.stepThrough();
			}
		}
		finally
		{
			if(stmt != null)
				stmt.dispose();
			
			returnLink(link);
		}
	}
}
