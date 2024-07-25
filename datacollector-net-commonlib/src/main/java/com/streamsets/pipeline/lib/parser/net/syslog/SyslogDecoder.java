package com.streamsets.pipeline.lib.parser.net.syslog;

import com.google.common.base.Throwables;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.impl.Utils;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.ByteToMessageDecoder;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.charset.Charset;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.MonthDay;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoField;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.regex.Pattern;

public class SyslogDecoder extends ByteToMessageDecoder {
   private static final Pattern TWO_SPACES = Pattern.compile("  ");
   private static final DateTimeFormatter rfc3164Format;
   public static final String RFC5424_TS_PATTERN = "yyyy-MM-dd'T'HH:mm:ss";
   private static final int RFC3164_LEN = 15;
   private static final int RFC5424_PREFIX_LEN = 19;
   private final LoadingCache timestampCache;
   private final Charset charset;
   private final Clock clock;

   public SyslogDecoder(Charset charset) {
      this(charset, Clock.systemUTC());
   }

   public SyslogDecoder(Charset charset, Clock clock) {
      this.charset = charset;
      this.clock = clock;
      this.timestampCache = buildTimestampCache(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss", Locale.US));
   }

   public static LoadingCache buildTimestampCache(final DateTimeFormatter timeParser) {
      return CacheBuilder.newBuilder().maximumSize(1000L).build(new CacheLoader<String, Long>() {
         public Long load(String key) {
            return LocalDateTime.from(timeParser.parse(key)).toInstant(ZoneOffset.UTC).toEpochMilli();
         }
      });
   }

   public void decodeStandaloneBuffer(ByteBuf buf, List resultMessages, InetSocketAddress sender, InetSocketAddress recipient) throws OnRecordErrorException {
      List results = new LinkedList();
      this.decode(null, buf, results, recipient, sender);
      Iterator var6 = results.iterator();

      while(var6.hasNext()) {
         Object result = var6.next();
         if (!(result instanceof SyslogMessage)) {
            throw new IllegalStateException(String.format("Found unexpected object type in results: %s", result.getClass().getName()));
         }

         resultMessages.add((SyslogMessage)result);
      }

   }

   protected void decode(ChannelHandlerContext ctx, ByteBuf in, List out) throws Exception {
      this.decode(ctx, in, out, null, null);
   }

   public void decode(ChannelHandlerContext ctx, ByteBuf buf, List out, InetSocketAddress recipient, InetSocketAddress sender) throws OnRecordErrorException {
      if (ctx != null) {
         SocketAddress socketAddress;
         if (sender == null) {
            socketAddress = ctx.channel().remoteAddress();
            if (socketAddress instanceof InetSocketAddress) {
               sender = (InetSocketAddress)socketAddress;
            }
         }

         if (recipient == null) {
            socketAddress = ctx.channel().localAddress();
            if (socketAddress instanceof InetSocketAddress) {
               recipient = (InetSocketAddress)socketAddress;
            }
         }
      }

      SyslogMessage syslogMsg = new SyslogMessage();
      String msg;
      if (sender != null) {
         msg = resolveHostAddressString(sender);
         syslogMsg.setSenderHost(msg);
         syslogMsg.setSenderAddress(resolveAddressString(msg, sender));
         syslogMsg.setSenderPort(sender.getPort());
      }

      msg = buf.toString(this.charset);
      int msgLen = msg.length();
      int curPos = 0;
      syslogMsg.setRawMessage(msg);
      if (msg.charAt(curPos) != '<') {
         throw new OnRecordErrorException(Errors.SYSLOG_01, new Object[]{"cannot find open bracket '<'", msg});
      } else {
         int endBracketPos = msg.indexOf(62);
         if (endBracketPos > 0 && endBracketPos <= 6) {
            String priority = msg.substring(1, endBracketPos);

            int pri;
            try {
               pri = Integer.parseInt(priority);
            } catch (NumberFormatException var22) {
               throw new OnRecordErrorException(Errors.SYSLOG_01, new Object[]{var22, msg, var22});
            }

            int facility = pri / 8;
            int severity = pri % 8;
            syslogMsg.setPriority(pri);
            syslogMsg.setFacility(facility);
            syslogMsg.setSeverity(severity);
            if (msgLen <= endBracketPos + 1) {
               throw new OnRecordErrorException(Errors.SYSLOG_02, new Object[]{msg});
            } else {
               curPos = endBracketPos + 1;
               if (msgLen > curPos + 2 && "1 ".equals(msg.substring(curPos, curPos + 2))) {
                  syslogMsg.setSyslogVersion(1);
                  curPos += 2;
               }

               char dateStartChar;
               for(dateStartChar = msg.charAt(curPos); dateStartChar == ' ' && curPos < msgLen - 1; dateStartChar = msg.charAt(curPos)) {
                  ++curPos;
               }

               long ts;
               int nextSpace;
               if (dateStartChar == '-') {
                  ts = this.clock.millis();
                  if (msgLen <= curPos + 2) {
                     throw new OnRecordErrorException(Errors.SYSLOG_03, new Object[]{msg});
                  }

                  curPos += 2;
               } else {
                  String tsString;
                  if (dateStartChar >= 'A' && dateStartChar <= 'Z') {
                     if (msgLen <= curPos + 15) {
                        throw new OnRecordErrorException(Errors.SYSLOG_04, new Object[]{msg});
                     }

                     tsString = msg.substring(curPos, curPos + 15);
                     ts = parseRfc3164Time(tsString);
                     curPos += 16;
                  } else {
                     nextSpace = msg.indexOf(32, curPos);
                     if (nextSpace == -1) {
                        throw new OnRecordErrorException(Errors.SYSLOG_04, new Object[]{msg});
                     }

                     tsString = msg.substring(curPos, nextSpace);
                     ts = this.parseRfc5424Date(tsString);
                     curPos = nextSpace + 1;
                  }
               }

               syslogMsg.setTimestamp(ts);
               nextSpace = msg.indexOf(32, curPos);
               if (nextSpace == -1) {
                  throw new OnRecordErrorException(Errors.SYSLOG_03, new Object[]{msg});
               } else {
                  String host = msg.substring(curPos, nextSpace);
                  syslogMsg.setHost(host);
                  if (msgLen > nextSpace + 1) {
                     curPos = nextSpace + 1;
                     syslogMsg.setRemainingMessage(msg.substring(curPos));
                  } else {
                     syslogMsg.setRemainingMessage("");
                  }

                  if (recipient != null) {
                     String receiverHost = resolveHostAddressString(recipient);
                     syslogMsg.setReceiverHost(receiverHost);
                     syslogMsg.setReceiverAddress(resolveAddressString(receiverHost, recipient));
                     syslogMsg.setReceiverPort(recipient.getPort());
                  }

                  out.add(syslogMsg);
                  buf.skipBytes(buf.readableBytes());
               }
            }
         } else {
            throw new OnRecordErrorException(Errors.SYSLOG_01, new Object[]{"cannot find end bracket '>'", msg});
         }
      }
   }

   public static String resolveHostAddressString(InetSocketAddress address) {
      String receiverHost = address.getHostString();
      if (receiverHost == null) {
         receiverHost = address.toString();
      }

      if (receiverHost.contains(":")) {
         receiverHost = "[" + receiverHost + "]";
      }

      return receiverHost;
   }

   public static String resolveAddressString(String hostName, InetSocketAddress address) {
      return hostName != null && address != null ? hostName + ":" + address.getPort() : null;
   }

   protected long parseRfc5424Date(String ts) throws OnRecordErrorException {
      return parseRfc5424Date(this.timestampCache, ts);
   }

   public static long parseRfc5424Date(LoadingCache cache, String tsStr) throws OnRecordErrorException {
      boolean includesTimezone = true;
      int curPos = 0;
      int msgLen = tsStr.length();
      if (msgLen <= 19) {
         throw new OnRecordErrorException(Errors.SYSLOG_09, new Object[]{tsStr});
      } else {
         String timestampPrefix = tsStr.substring(curPos, 19);

         long ts;
         try {
            ts = (Long)cache.get(timestampPrefix);
         } catch (ExecutionException var14) {
            Throwable cause = Throwables.getRootCause(var14);
            if (cause instanceof IllegalArgumentException) {
               throw new OnRecordErrorException(Errors.SYSLOG_05, new Object[]{cause, timestampPrefix, cause});
            }

            throw new IllegalStateException(Utils.format(Errors.SYSLOG_05.getMessage(), new Object[]{cause, timestampPrefix}), cause);
         }

         curPos += 19;
         if (tsStr.charAt(curPos) == '.') {
            boolean foundEnd = false;
            int endMillisPos = curPos + 1;
            if (msgLen <= endMillisPos) {
               throw new OnRecordErrorException(Errors.SYSLOG_06, new Object[]{tsStr});
            }

            while(true) {
               int fractionalPositions;
               while(!foundEnd && endMillisPos < msgLen) {
                  fractionalPositions = tsStr.charAt(endMillisPos);
                  if (fractionalPositions >= 48 && fractionalPositions <= 57) {
                     ++endMillisPos;
                  } else {
                     foundEnd = true;
                  }
               }

               includesTimezone = foundEnd;
               if (!foundEnd) {
                  --endMillisPos;
               }

               fractionalPositions = endMillisPos - (curPos + 1);
               if (fractionalPositions <= 0) {
                  throw new OnRecordErrorException(Errors.SYSLOG_07, new Object[]{tsStr});
               }

               long milliseconds = Long.parseLong(tsStr.substring(curPos + 1, endMillisPos));
               if (fractionalPositions > 3) {
                  milliseconds = (long)((double)milliseconds / Math.pow(10.0, (double)(fractionalPositions - 3)));
               } else if (fractionalPositions < 3) {
                  milliseconds = (long)((double)milliseconds * Math.pow(10.0, (double)(3 - fractionalPositions)));
               }

               ts += milliseconds;
               curPos = endMillisPos;
               break;
            }
         }

         if (includesTimezone) {
            char tzFirst = tsStr.charAt(curPos);
            if (tzFirst != 'Z' && (tzFirst == '+' || tzFirst == '-')) {
               if (msgLen <= curPos + 5) {
                  throw new OnRecordErrorException(Errors.SYSLOG_08, new Object[]{tsStr});
               }

               byte polarity;
               if (tzFirst == '+') {
                  polarity = 1;
               } else {
                  polarity = -1;
               }

               char[] h = new char[5];
               int hourOffset = 0;

               while(true) {
                  if (hourOffset >= 5) {
                     if (h[0] < '0' || h[0] > '9' || h[1] < '0' || h[1] > '9' || h[2] != ':' || h[3] < '0' || h[3] > '9' || h[4] < '0' || h[4] > '9') {
                        throw new OnRecordErrorException(Errors.SYSLOG_08, new Object[]{tsStr});
                     }

                     try {
                        hourOffset = Integer.parseInt(tsStr.substring(curPos + 1, curPos + 3));
                        int minOffset = Integer.parseInt(tsStr.substring(curPos + 4, curPos + 6));
                        ts -= (long)polarity * ((long)hourOffset * 60L + (long)minOffset) * 60000L;
                        break;
                     } catch (NumberFormatException var13) {
                        throw new OnRecordErrorException(Errors.SYSLOG_08, new Object[]{tsStr, var13});
                     }
                  }

                  h[hourOffset] = tsStr.charAt(curPos + 1 + hourOffset);
                  ++hourOffset;
               }
            }
         }

         return ts;
      }
   }

   public static long parseRfc3164Time(String ts) throws OnRecordErrorException {
      LocalDateTime now = LocalDateTime.now();
      int year = now.getYear();
      ts = TWO_SPACES.matcher(ts).replaceFirst(" ");

      LocalDateTime date;
      try {
         MonthDay monthDay = MonthDay.parse(ts, rfc3164Format);
         LocalTime time = LocalTime.parse(ts, rfc3164Format);
         date = now.with(ChronoField.MILLI_OF_SECOND, 0L);
         date = date.withMonth(monthDay.getMonthValue()).withDayOfMonth(monthDay.getDayOfMonth());
         date = date.withHour(time.getHour()).withMinute(time.getMinute()).withSecond(time.getSecond());
      } catch (DateTimeParseException var6) {
         throw new OnRecordErrorException(Errors.SYSLOG_10, new Object[]{ts, var6});
      }

      LocalDateTime fixed = date;
      if (date.isAfter(now) && date.minusMonths(1L).isAfter(now)) {
         fixed = date.withYear(year - 1);
      } else if (date.isBefore(now) && date.plusMonths(11L).isBefore(now)) {
         fixed = date.withYear(year + 1);
      }

      return fixed.toInstant(ZoneOffset.UTC).toEpochMilli();
   }

   static {
      rfc3164Format = DateTimeFormatter.ofPattern("MMM d HH:mm:ss", Locale.US);
   }
}
