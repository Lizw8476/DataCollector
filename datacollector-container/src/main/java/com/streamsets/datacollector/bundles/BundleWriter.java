package com.streamsets.datacollector.bundles;

import com.fasterxml.jackson.core.JsonGenerator;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.Properties;

public interface BundleWriter {
   void markStartOfFile(String var1) throws IOException;

   void markEndOfFile() throws IOException;

   void write(String var1) throws IOException;

   void writeLn(String var1) throws IOException;

   void write(String var1, Properties var2) throws IOException;

   void write(String var1, InputStream var2) throws IOException;

   void write(String var1, Path var2) throws IOException;

   void write(String var1, Path var2, long var3) throws IOException;

   void writeJson(String var1, Object var2) throws IOException;

   JsonGenerator createGenerator(String var1) throws IOException;
}
