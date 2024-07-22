package _ss_com.google.protobuf;

import java.util.List;

public interface ApiOrBuilder extends MessageOrBuilder {
   String getName();

   ByteString getNameBytes();

   List getMethodsList();

   Method getMethods(int var1);

   int getMethodsCount();

   List getMethodsOrBuilderList();

   MethodOrBuilder getMethodsOrBuilder(int var1);

   List getOptionsList();

   Option getOptions(int var1);

   int getOptionsCount();

   List getOptionsOrBuilderList();

   OptionOrBuilder getOptionsOrBuilder(int var1);

   String getVersion();

   ByteString getVersionBytes();

   boolean hasSourceContext();

   SourceContext getSourceContext();

   SourceContextOrBuilder getSourceContextOrBuilder();

   List getMixinsList();

   Mixin getMixins(int var1);

   int getMixinsCount();

   List getMixinsOrBuilderList();

   MixinOrBuilder getMixinsOrBuilder(int var1);

   int getSyntaxValue();

   Syntax getSyntax();
}
