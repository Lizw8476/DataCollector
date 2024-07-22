package _ss_com.google.protobuf;

import java.io.IOException;
import java.util.Map;

@CheckReturnValue
abstract class ExtensionSchema {
   abstract boolean hasExtensions(MessageLite var1);

   abstract FieldSet getExtensions(Object var1);

   abstract void setExtensions(Object var1, FieldSet var2);

   abstract FieldSet getMutableExtensions(Object var1);

   abstract void makeImmutable(Object var1);

   abstract Object parseExtension(Object var1, Reader var2, Object var3, ExtensionRegistryLite var4, FieldSet var5, Object var6, UnknownFieldSchema var7) throws IOException;

   abstract int extensionNumber(Map.Entry var1);

   abstract void serializeExtension(Writer var1, Map.Entry var2) throws IOException;

   abstract Object findExtensionByNumber(ExtensionRegistryLite var1, MessageLite var2, int var3);

   abstract void parseLengthPrefixedMessageSetItem(Reader var1, Object var2, ExtensionRegistryLite var3, FieldSet var4) throws IOException;

   abstract void parseMessageSetItem(ByteString var1, Object var2, ExtensionRegistryLite var3, FieldSet var4) throws IOException;
}
