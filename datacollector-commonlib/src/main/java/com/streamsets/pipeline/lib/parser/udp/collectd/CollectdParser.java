package com.streamsets.pipeline.lib.parser.udp.collectd;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import com.google.common.io.Resources;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.parser.udp.AbstractParser;
import io.netty.buffer.ByteBuf;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteOrder;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CollectdParser extends AbstractParser {
   private static final Logger LOG = LoggerFactory.getLogger(CollectdParser.class);
   private static final int HOST = 0;
   private static final int TIME = 1;
   private static final int TIME_HIRES = 8;
   private static final int PLUGIN = 2;
   private static final int PLUGIN_INSTANCE = 3;
   private static final int TYPE = 4;
   private static final int TYPE_INSTANCE = 5;
   private static final int VALUES = 6;
   private static final int INTERVAL = 7;
   private static final int INTERVAL_HIRES = 9;
   private static final int MESSAGE = 256;
   private static final int SEVERITY = 257;
   private static final int SIGNATURE = 512;
   private static final int ENCRYPTION = 528;
   private static final ImmutableMap PART_TYPES = (new ImmutableMap.Builder()).put(0, "host").put(1, "time").put(8, "time_hires").put(2, "plugin").put(3, "plugin_instance").put(4, "type").put(5, "type_instance").put(6, "values").put(7, "interval").put(9, "interval_hires").put(256, "message").put(257, "severity").put(512, "signature").put(528, "encryption").build();
   private static final byte COUNTER = 0;
   private static final byte GAUGE = 1;
   private static final byte DERIVE = 2;
   private static final byte ABSOLUTE = 3;
   private static final ImmutableMap VALUE_TYPES = (new ImmutableMap.Builder()).put((byte)0, "counter").put((byte)1, "gauge").put((byte)2, "derive").put((byte)3, "absolute").build();
   private static final Set PLUGIN_TYPE_FIELDS;
   private static final Set COLLECTD_TYPE_FIELDS;
   private final boolean convertTime;
   private final boolean excludeInterval;
   private final Charset charset;
   private SecurityLevel securityLevel;
   private long recordId;
   private List records;
   private Map fields;
   private Map typesDb;
   private Map authKeys;

   public CollectdParser(ProtoConfigurableEntity.Context context, boolean convertTime, String typesDbPath, boolean excludeInterval, String authFilePath, Charset charset) {
      super(context);
      this.securityLevel = CollectdParser.SecurityLevel.NONE;
      this.recordId = 0L;
      this.convertTime = convertTime;
      this.excludeInterval = excludeInterval;
      this.charset = charset;
      this.loadAuthFile(authFilePath);
      this.loadTypesDb(typesDbPath);
   }

   private void loadAuthFile(String authFileLocation) {
      this.authKeys = new HashMap();
      if (authFileLocation != null && !authFileLocation.isEmpty()) {
         try {
            Path authFilePath = FileSystems.getDefault().getPath(authFileLocation);
            List lines = Files.readAllLines(authFilePath, this.charset);
            Iterator var4 = lines.iterator();

            while(var4.hasNext()) {
               String line = (String)var4.next();
               String[] auth = line.split(":");
               this.authKeys.put(auth[0].trim(), auth[1].trim());
            }
         } catch (IOException var7) {
            LOG.error("Failed to read auth file.", var7);
         }

         this.securityLevel = CollectdParser.SecurityLevel.SIGN;
      } else {
         this.securityLevel = CollectdParser.SecurityLevel.NONE;
      }
   }

   private void loadTypesDb(String typesDbLocation) {
      this.typesDb = new HashMap();

      try {
         List lines;
         if (typesDbLocation != null && !typesDbLocation.isEmpty()) {
            Path typesDbFile = FileSystems.getDefault().getPath(typesDbLocation);
            lines = Files.readAllLines(typesDbFile, this.charset);
         } else {
            lines = Resources.readLines(Resources.getResource("types.db"), Charset.defaultCharset());
         }

         Iterator var15 = lines.iterator();

         while(true) {
            String trimmed;
            do {
               do {
                  if (!var15.hasNext()) {
                     return;
                  }

                  String line = (String)var15.next();
                  trimmed = line.trim();
               } while(trimmed.isEmpty());
            } while(trimmed.startsWith("#"));

            String[] parts = trimmed.split("\\s+", 2);
            String dataSetName = parts[0];
            String[] typeSpecs = parts[1].split(",");
            List typeParams = new ArrayList();
            String[] var10 = typeSpecs;
            int var11 = typeSpecs.length;

            for(int var12 = 0; var12 < var11; ++var12) {
               String typeSpec = var10[var12];
               typeParams.add(typeSpec.trim().split(":")[0]);
            }

            this.typesDb.put(dataSetName, typeParams);
         }
      } catch (IOException var14) {
         LOG.error("Failed to parse type db.", var14);
      }
   }

   public List parse(ByteBuf buf, InetSocketAddress recipient, InetSocketAddress sender) throws OnRecordErrorException {
      int offset = 0;
      this.records = new LinkedList();

      for(this.fields = new HashMap(); offset < buf.readableBytes(); offset = this.parsePart(offset, buf, this.fields)) {
      }

      return this.records;
   }

   private int parsePart(int startOffset, ByteBuf buf, Map fields) throws OnRecordErrorException {
      int type = buf.getUnsignedShort(startOffset);
      int offset = startOffset + 2;
      int length = buf.getUnsignedShort(offset);
      offset += 2;
      switch (type) {
         case 0:
         case 2:
         case 3:
         case 4:
         case 5:
         case 256:
            this.pruneFields(type);
            fields.put((String)PART_TYPES.get(type), Field.create(this.parseString(offset, length, buf)));
            offset += length - 4;
            break;
         case 1:
         case 7:
         case 257:
            if (type != 7 || !this.excludeInterval) {
               fields.put((String)PART_TYPES.get(type), Field.create(this.parseNumeric(offset, buf)));
            }

            offset += 8;
            break;
         case 6:
            offset = this.parseValues(offset, buf);
            this.startNewRecord();
            break;
         case 8:
         case 9:
            if (type != 9 || !this.excludeInterval) {
               long value = this.parseNumeric(offset, buf);
               if (this.convertTime) {
                  value = (long)((double)value * Math.pow(2.0, -30.0) * 1000.0);
                  type = type == 8 ? 1 : 7;
               }

               fields.put((String)PART_TYPES.get(type), Field.create(value));
            }

            offset += 8;
            break;
         case 512:
            if (!this.verifySignature(offset, length, buf)) {
               throw new OnRecordErrorException(Errors.COLLECTD_02, new Object[0]);
            }

            offset += length - 4;
            break;
         case 528:
            String user = this.parseUser(offset, buf);
            offset += 2 + user.length();
            byte[] iv = this.parseIv(offset, buf);
            offset += 16;
            this.decrypt(offset, length, buf, user, iv);
            offset += 20;
            break;
         default:
            LOG.warn("Unrecognized part type: {}", type);
            offset += length - 4;
      }

      return offset;
   }

   private void pruneFields(int type) {
      ArrayList toRemove;
      Iterator var3;
      String fieldName;
      toRemove = new ArrayList();
      label39:
      switch (type) {
         case 2:
            var3 = this.fields.keySet().iterator();

            while(true) {
               if (!var3.hasNext()) {
                  break label39;
               }

               fieldName = (String)var3.next();
               if (!PLUGIN_TYPE_FIELDS.contains(fieldName)) {
                  toRemove.add(fieldName);
               }
            }
         case 4:
            var3 = this.fields.keySet().iterator();

            while(var3.hasNext()) {
               fieldName = (String)var3.next();
               if (!COLLECTD_TYPE_FIELDS.contains(fieldName)) {
                  toRemove.add(fieldName);
               }
            }
      }

      var3 = toRemove.iterator();

      while(var3.hasNext()) {
         fieldName = (String)var3.next();
         this.fields.remove(fieldName);
      }

   }

   private void startNewRecord() {
      Record record = this.context.createRecord(((Field)this.fields.get(PART_TYPES.get(0))).getValueAsString() + "::" + this.recordId++);
      record.set(Field.create(this.fields));
      this.records.add(record);
      this.fields = new HashMap(this.fields);
   }

   private long parseNumeric(int offset, ByteBuf buf) {
      return buf.getLong(offset);
   }

   private String parseString(int offset, int length, ByteBuf buf) {
      byte[] bytes = new byte[length - 5];
      buf.getBytes(offset, bytes, 0, length - 5);
      return new String(bytes, StandardCharsets.UTF_8);
   }

   private int parseValues(int startOffset, ByteBuf buf) throws OnRecordErrorException {
      int numValues = buf.getUnsignedShort(startOffset);
      int offset = startOffset + 2;

      ArrayList types;
      for(types = new ArrayList(numValues); numValues-- > 0; ++offset) {
         types.add(buf.getByte(offset));
      }

      for(int i = 0; i < types.size(); ++i) {
         Byte type = (Byte)types.get(i);
         String label = this.getValueLabel(i, type);
         switch (type) {
            case 0:
               this.fields.put(label, Field.create(buf.getUnsignedInt(offset)));
               offset += 8;
               break;
            case 1:
               this.fields.put(label, Field.create(buf.order(ByteOrder.LITTLE_ENDIAN).getDouble(offset)));
               offset += 8;
               break;
            case 2:
               this.fields.put(label, Field.create(buf.getLong(offset)));
               offset += 8;
               break;
            case 3:
               this.fields.put(label, Field.create(buf.getUnsignedInt(offset)));
               offset += 8;
               break;
            default:
               throw new OnRecordErrorException(Errors.COLLECTD_01, new Object[]{type});
         }
      }

      return offset;
   }

   private String getValueLabel(int index, Byte type) {
      String label = (String)VALUE_TYPES.get(type);
      if (this.typesDb.containsKey(((Field)this.fields.get(PART_TYPES.get(4))).getValueAsString())) {
         label = (String)((List)this.typesDb.get(((Field)this.fields.get(PART_TYPES.get(4))).getValueAsString())).get(index);
      }

      return label;
   }

   private String parseUser(int offset, ByteBuf buf) {
      int userLength = buf.getUnsignedShort(offset);
      byte[] userBytes = new byte[userLength];
      buf.getBytes(offset + 2, userBytes, 0, userLength);
      return new String(userBytes, StandardCharsets.UTF_8);
   }

   private byte[] parseIv(int offset, ByteBuf buf) {
      byte[] iv = new byte[16];
      buf.getBytes(offset, iv, 0, 16);
      return iv;
   }

   private boolean verifySignature(int offset, int length, ByteBuf buf) throws OnRecordErrorException {
      boolean isVerified = false;
      if (this.securityLevel == CollectdParser.SecurityLevel.NONE) {
         return true;
      } else {
         if (length < 33) {
            LOG.warn("No username");
         }

         if (length < 32) {
            LOG.warn("invalid signature");
         }

         byte[] signature = new byte[32];
         buf.getBytes(offset, signature, 0, 32);
         int userLength = length - offset - 32;
         byte[] userBytes = new byte[userLength];
         buf.getBytes(offset + 32, userBytes, 0, userLength);
         String username = new String(userBytes, StandardCharsets.UTF_8);
         if (!this.authKeys.containsKey(username)) {
            throw new OnRecordErrorException(Errors.COLLECTD_03, new Object[]{"Auth File doesn't contain requested user: " + username});
         } else {
            String key = (String)this.authKeys.get(username);

            try {
               Mac sha256HMAC = Mac.getInstance("HmacSHA256");
               SecretKeySpec secretKey = new SecretKeySpec(key.getBytes(this.charset), "HmacSHA256");
               sha256HMAC.init(secretKey);
               int userPayloadLength = buf.capacity() - length + username.length();
               byte[] userPayload = new byte[userPayloadLength];
               buf.getBytes(offset + 32, userPayload, 0, userPayloadLength);
               isVerified = Arrays.equals(sha256HMAC.doFinal(userPayload), signature);
               return isVerified;
            } catch (InvalidKeyException | NoSuchAlgorithmException var14) {
               throw new OnRecordErrorException(Errors.COLLECTD_02, new Object[]{var14.toString()});
            }
         }
      }
   }

   private void decrypt(int offset, int length, ByteBuf buf, String user, byte[] iv) throws OnRecordErrorException {
      int contentLength = length - offset;
      if (contentLength < 26) {
         throw new OnRecordErrorException(Errors.COLLECTD_03, new Object[]{"Content Length was: " + contentLength});
      } else if (!this.authKeys.containsKey(user)) {
         throw new OnRecordErrorException(Errors.COLLECTD_03, new Object[]{"Auth File doesn't contain requested user: " + user});
      } else {
         String key = (String)this.authKeys.get(user);

         try {
            MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
            sha256.update(key.getBytes(this.charset));
            Cipher cipher = Cipher.getInstance("AES/OFB/NoPadding");
            SecretKeySpec keySpec = new SecretKeySpec(sha256.digest(), "AES");
            IvParameterSpec ivSpec = new IvParameterSpec(iv);
            cipher.init(2, keySpec, ivSpec);
            byte[] encrypted = new byte[contentLength];
            buf.getBytes(offset, encrypted, 0, contentLength);
            byte[] decrypted = cipher.doFinal(encrypted);
            if (!this.verifySha1Sum(decrypted)) {
               throw new OnRecordErrorException(Errors.COLLECTD_03, new Object[]{"SHA-1 Checksum Failed"});
            } else {
               buf.setBytes(offset, decrypted);
            }
         } catch (GeneralSecurityException var14) {
            throw new OnRecordErrorException(Errors.COLLECTD_03, new Object[]{var14.toString()});
         }
      }
   }

   private boolean verifySha1Sum(byte[] decryptedPayload) throws OnRecordErrorException {
      boolean checksumValid = false;

      try {
         MessageDigest sha1 = MessageDigest.getInstance("SHA-1");
         sha1.update(decryptedPayload, 20, decryptedPayload.length - 20);
         byte[] includedSha1 = Arrays.copyOfRange(decryptedPayload, 0, 20);
         byte[] digest = sha1.digest();
         if (Arrays.equals(digest, includedSha1)) {
            checksumValid = true;
         }

         return checksumValid;
      } catch (NoSuchAlgorithmException var6) {
         throw new OnRecordErrorException(Errors.COLLECTD_03, new Object[]{"Could not load SHA-1 digest algorithm."});
      }
   }

   static {
      PLUGIN_TYPE_FIELDS = ImmutableSet.of((String)PART_TYPES.get(0), (String)PART_TYPES.get(1), (String)PART_TYPES.get(8), (String)PART_TYPES.get(5), (String)PART_TYPES.get(257), (String)PART_TYPES.get(7), new String[]{(String)PART_TYPES.get(9)});
      COLLECTD_TYPE_FIELDS = ImmutableSet.of((String)PART_TYPES.get(0), (String)PART_TYPES.get(1), (String)PART_TYPES.get(8), (String)PART_TYPES.get(2), (String)PART_TYPES.get(3), (String)PART_TYPES.get(5), new String[]{(String)PART_TYPES.get(257), (String)PART_TYPES.get(7), (String)PART_TYPES.get(9)});
   }

   static enum SecurityLevel {
      NONE,
      SIGN,
      ENCRYPT;

      // $FF: synthetic method
      private static SecurityLevel[] $values() {
         return new SecurityLevel[]{NONE, SIGN, ENCRYPT};
      }
   }
}
