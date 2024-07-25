package com.streamsets.pipeline.lib.hashing;

import com.google.common.hash.Funnel;
import com.google.common.hash.HashFunction;
import com.google.common.hash.Hashing;
import com.google.common.hash.PrimitiveSink;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.util.FieldRegexUtil;
import java.nio.CharBuffer;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

public final class HashingUtil {
   public static HashFunction getHasher(HashType hashType) {
      switch (hashType) {
         case MURMUR3_128:
            return Hashing.murmur3_128();
         case MURMUR3_32:
            return Hashing.murmur3_32();
         case SIPHASH24:
            return Hashing.sipHash24();
         case MD5:
            return Hashing.md5();
         case SHA1:
            return Hashing.sha1();
         case SHA256:
            return Hashing.sha256();
         case SHA512:
            return Hashing.sha512();
         case ADLER32:
            return Hashing.adler32();
         case CRC32:
            return Hashing.crc32();
         case CRC32C:
            return Hashing.crc32c();
         default:
            throw new IllegalArgumentException(Utils.format("Unsupported Hashing Algorithm: {}", new Object[]{hashType.name()}));
      }
   }

   public static RecordFunnel getRecordFunnel(Collection fieldsToHash, boolean includeRecordHeader, boolean useSeparators, char separator) {
      return fieldsToHash != null && !fieldsToHash.isEmpty() ? new RecordFunnel(fieldsToHash, includeRecordHeader, useSeparators, separator) : new RecordFunnel();
   }

   public static enum HashType {
      MURMUR3_128,
      MURMUR3_32,
      SIPHASH24,
      MD5,
      SHA1,
      SHA256,
      SHA512,
      ADLER32,
      CRC32,
      CRC32C;

      // $FF: synthetic method
      private static HashType[] $values() {
         return new HashType[]{MURMUR3_128, MURMUR3_32, SIPHASH24, MD5, SHA1, SHA256, SHA512, ADLER32, CRC32, CRC32C};
      }
   }

   public static class RecordFunnel implements Funnel<Record> {
      private Collection fieldsToHash;
      private boolean includeRecordHeader;
      private boolean useSeparators;
      private Character separator;

      private RecordFunnel() {
         this.fieldsToHash = null;
         this.includeRecordHeader = false;
         this.useSeparators = false;
         this.separator = '\u0000';
      }

      public RecordFunnel(Collection fieldsToHash, boolean includeRecordHeader, boolean useSeparators, Character separator) {
         this.fieldsToHash = null;
         this.includeRecordHeader = false;
         this.useSeparators = false;
         this.separator = '\u0000';
         this.fieldsToHash = fieldsToHash;
         this.includeRecordHeader = includeRecordHeader;
         this.useSeparators = useSeparators;
         this.separator = separator;
      }

      protected List getFieldsToHash(Record record) {
         Set fieldPaths = record.getEscapedFieldPaths();
         List fields = new ArrayList();
         if (this.fieldsToHash != null) {
            Iterator var4 = this.fieldsToHash.iterator();

            while(var4.hasNext()) {
               String field = (String)var4.next();
               List matchingFieldPaths = FieldRegexUtil.getMatchingFieldPaths(field, fieldPaths);
               Collections.sort(matchingFieldPaths);
               fields.addAll(matchingFieldPaths);
            }
         } else {
            fields = new ArrayList(record.getEscapedFieldPaths());
            Collections.sort(fields);
         }

         return fields;
      }

      @Override
      public void funnel(Record record, PrimitiveSink sink) {
         Iterator var3 = this.getFieldsToHash(record).iterator();

         String path;
         while(var3.hasNext()) {
            path = (String)var3.next();
            Field field = record.get(path);
            if (field == null) {
               throw new IllegalArgumentException(Utils.format("Field Path {}  does not exist in the record", new Object[]{path}));
            }

            if (field.getValue() != null) {
               switch (field.getType()) {
                  case BOOLEAN:
                     sink.putBoolean(field.getValueAsBoolean());
                     break;
                  case CHAR:
                     sink.putChar(field.getValueAsChar());
                     break;
                  case BYTE:
                     sink.putByte(field.getValueAsByte());
                     break;
                  case SHORT:
                     sink.putShort(field.getValueAsShort());
                     break;
                  case INTEGER:
                     sink.putInt(field.getValueAsInteger());
                     break;
                  case LONG:
                     sink.putLong(field.getValueAsLong());
                     break;
                  case FLOAT:
                     sink.putFloat(field.getValueAsFloat());
                     break;
                  case DOUBLE:
                     sink.putDouble(field.getValueAsDouble());
                     break;
                  case DATE:
                     sink.putLong(field.getValueAsDate().getTime());
                     break;
                  case TIME:
                     sink.putLong(field.getValueAsTime().getTime());
                     break;
                  case DATETIME:
                     sink.putLong(field.getValueAsDatetime().getTime());
                     break;
                  case DECIMAL:
                  case STRING:
                     sink.putString(field.getValueAsString(), Charset.defaultCharset());
                     break;
                  case BYTE_ARRAY:
                     sink.putBytes(field.getValueAsByteArray());
                     break;
                  case FILE_REF:
                     throw new IllegalStateException(Utils.format("Hashing not supported for field: {} of type {}", new Object[]{path, field.getType()}));
               }
            } else {
               sink.putBoolean(true);
            }

            if (this.useSeparators) {
               sink.putString(CharBuffer.wrap(new char[]{this.separator}), Charset.forName("UTF-8"));
            }
         }

         if (this.includeRecordHeader) {
            var3 = record.getHeader().getAttributeNames().iterator();

            while(var3.hasNext()) {
               path = (String)var3.next();
               String headerAttr = record.getHeader().getAttribute(path);
               if (headerAttr != null) {
                  sink.putString(headerAttr, Charset.defaultCharset());
               } else {
                  sink.putBoolean(true);
               }

               if (this.useSeparators) {
                  sink.putString(CharBuffer.wrap(new char[]{this.separator}), Charset.forName("UTF-8"));
               }
            }
         }

      }

      // $FF: synthetic method
      RecordFunnel(Object x0) {
         this();
      }
   }
}
