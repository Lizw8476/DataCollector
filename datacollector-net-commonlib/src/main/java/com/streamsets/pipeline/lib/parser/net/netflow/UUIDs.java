package com.streamsets.pipeline.lib.parser.net.netflow;

import com.google.common.base.Charsets;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.net.UnknownHostException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Calendar;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Properties;
import java.util.Random;
import java.util.Set;
import java.util.TimeZone;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

public final class UUIDs {
   public static final Random RAND = new Random(System.currentTimeMillis());
   private static final long START_EPOCH = makeEpoch();
   private static final long CLOCK_SEQ_AND_NODE = makeClockSeqAndNode();
   private static final long MIN_CLOCK_SEQ_AND_NODE = -9187201950435737472L;
   private static final long MAX_CLOCK_SEQ_AND_NODE = 9187201950435737471L;
   private static final AtomicLong lastTimestamp = new AtomicLong(0L);

   private UUIDs() {
   }

   private static long makeEpoch() {
      Calendar c = Calendar.getInstance(TimeZone.getTimeZone("GMT-0"));
      c.set(1, 1582);
      c.set(2, 9);
      c.set(5, 15);
      c.set(11, 0);
      c.set(12, 0);
      c.set(13, 0);
      c.set(14, 0);
      return c.getTimeInMillis();
   }

   private static long makeNode() {
      try {
         MessageDigest digest = MessageDigest.getInstance("MD5");
         Iterator var1 = getAllLocalAddresses().iterator();

         while(var1.hasNext()) {
            String address = (String)var1.next();
            update(digest, address);
         }

         Properties props = System.getProperties();
         update(digest, props.getProperty("java.vendor"));
         update(digest, props.getProperty("java.vendor.url"));
         update(digest, props.getProperty("java.version"));
         update(digest, props.getProperty("os.arch"));
         update(digest, props.getProperty("os.name"));
         update(digest, props.getProperty("os.version"));
         byte[] hash = digest.digest();
         long node = 0L;

         for(int i = 0; i < 6; ++i) {
            node |= (255L & (long)hash[i]) << i * 8;
         }

         return node | 1099511627776L;
      } catch (NoSuchAlgorithmException var6) {
         throw new RuntimeException(var6);
      }
   }

   private static void update(MessageDigest digest, String value) {
      if (value != null) {
         digest.update(value.getBytes(Charsets.UTF_8));
      }

   }

   private static long makeClockSeqAndNode() {
      long clock = RAND.nextLong();
      long node = makeNode();
      long lsb = 0L;
      lsb |= (clock & 16383L) << 48;
      lsb |= Long.MIN_VALUE;
      lsb |= node;
      return lsb;
   }

   public static UUID random() {
      return UUID.randomUUID();
   }

   public static UUID timeBased() {
      return new UUID(makeMSB(getCurrentTimestamp()), CLOCK_SEQ_AND_NODE);
   }

   public static UUID startOf(long timestamp) {
      return new UUID(makeMSB(fromUnixTimestamp(timestamp)), -9187201950435737472L);
   }

   public static UUID startOfJavaTimestamp(long timestamp) {
      return new UUID(makeMSB(fromJavaTimestamp(timestamp)), -9187201950435737472L);
   }

   public static UUID endOf(long timestamp) {
      long uuidTstamp = fromUnixTimestamp(timestamp + 1L) - 1L;
      return new UUID(makeMSB(uuidTstamp), 9187201950435737471L);
   }

   public static long unixTimestamp(UUID uuid) {
      if (uuid.version() != 1) {
         throw new IllegalArgumentException(String.format("Can only retrieve the unix timestamp for version 1 uuid (provided version %d)", uuid.version()));
      } else {
         long timestamp = uuid.timestamp();
         return timestamp / 10000L + START_EPOCH;
      }
   }

   private static long getCurrentTimestamp() {
      while(true) {
         long now = fromUnixTimestamp(System.currentTimeMillis());
         long last = lastTimestamp.get();
         if (now > last) {
            if (lastTimestamp.compareAndSet(last, now)) {
               return now;
            }
         } else {
            long lastMillis = millisOf(last);
            if (millisOf(now) < millisOf(last)) {
               return lastTimestamp.incrementAndGet();
            }

            long candidate = last + 1L;
            if (millisOf(candidate) == lastMillis && lastTimestamp.compareAndSet(last, candidate)) {
               return candidate;
            }
         }
      }
   }

   static long fromUnixTimestamp(long tstamp) {
      return (tstamp - START_EPOCH) * 10000L;
   }

   static long fromJavaTimestamp(long tstamp) {
      return (tstamp - START_EPOCH) * 10L;
   }

   private static long millisOf(long timestamp) {
      return timestamp / 10000L;
   }

   public static long makeMSB(long timestamp) {
      long msb = 0L;
      msb |= (4294967295L & timestamp) << 32;
      msb |= (281470681743360L & timestamp) >>> 16;
      msb |= (1152640029630136320L & timestamp) >>> 48;
      msb |= 4096L;
      return msb;
   }

   private static Set getAllLocalAddresses() {
      Set allIps = new HashSet();

      try {
         InetAddress localhost = InetAddress.getLocalHost();
         allIps.add(localhost.toString());
         allIps.add(localhost.getCanonicalHostName());
         InetAddress[] allMyIps = InetAddress.getAllByName(localhost.getCanonicalHostName());
         if (allMyIps != null) {
            for(int i = 0; i < allMyIps.length; ++i) {
               allIps.add(allMyIps[i].toString());
            }
         }
      } catch (UnknownHostException var5) {
      }

      try {
         Enumeration en = NetworkInterface.getNetworkInterfaces();
         if (en != null) {
            while(en.hasMoreElements()) {
               Enumeration enumIpAddr = ((NetworkInterface)en.nextElement()).getInetAddresses();

               while(enumIpAddr.hasMoreElements()) {
                  allIps.add(((InetAddress)enumIpAddr.nextElement()).toString());
               }
            }
         }
      } catch (SocketException var4) {
      }

      return allIps;
   }
}
