package _ss_com.google.protobuf;

import java.io.IOException;

@CheckReturnValue
abstract class UnknownFieldSchema {
   abstract boolean shouldDiscardUnknownFields(Reader var1);

   abstract void addVarint(Object var1, int var2, long var3);

   abstract void addFixed32(Object var1, int var2, int var3);

   abstract void addFixed64(Object var1, int var2, long var3);

   abstract void addLengthDelimited(Object var1, int var2, ByteString var3);

   abstract void addGroup(Object var1, int var2, Object var3);

   abstract Object newBuilder();

   abstract Object toImmutable(Object var1);

   abstract void setToMessage(Object var1, Object var2);

   abstract Object getFromMessage(Object var1);

   abstract Object getBuilderFromMessage(Object var1);

   abstract void setBuilderToMessage(Object var1, Object var2);

   abstract void makeImmutable(Object var1);

   final boolean mergeOneFieldFrom(Object var1, Reader var2) throws IOException {
      // $FF: Couldn't be decompiled
   }

   final void mergeFrom(Object unknownFields, Reader reader) throws IOException {
      while(reader.getFieldNumber() != Integer.MAX_VALUE && this.mergeOneFieldFrom(unknownFields, reader)) {
      }

   }

   abstract void writeTo(Object var1, Writer var2) throws IOException;

   abstract void writeAsMessageSetTo(Object var1, Writer var2) throws IOException;

   abstract Object merge(Object var1, Object var2);

   abstract int getSerializedSizeAsMessageSet(Object var1);

   abstract int getSerializedSize(Object var1);
}
