package _ss_com.google.protobuf;

import java.util.List;

public interface EnumOrBuilder extends MessageOrBuilder {
   String getName();

   ByteString getNameBytes();

   List getEnumvalueList();

   EnumValue getEnumvalue(int var1);

   int getEnumvalueCount();

   List getEnumvalueOrBuilderList();

   EnumValueOrBuilder getEnumvalueOrBuilder(int var1);

   List getOptionsList();

   Option getOptions(int var1);

   int getOptionsCount();

   List getOptionsOrBuilderList();

   OptionOrBuilder getOptionsOrBuilder(int var1);

   boolean hasSourceContext();

   SourceContext getSourceContext();

   SourceContextOrBuilder getSourceContextOrBuilder();

   int getSyntaxValue();

   Syntax getSyntax();
}
