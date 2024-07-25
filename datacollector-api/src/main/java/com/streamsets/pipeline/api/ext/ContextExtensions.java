package com.streamsets.pipeline.api.ext;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ext.json.Mode;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.Reader;
import java.io.Writer;
import java.util.List;

public interface ContextExtensions {
   RecordReader createRecordReader(InputStream var1, long var2, int var4) throws IOException;

   RecordWriter createRecordWriter(OutputStream var1) throws IOException;

   void notify(List var1, String var2, String var3) throws StageException;

   Sampler getSampler();

   JsonObjectReader createJsonObjectReader(Reader var1, long var2, int var4, Mode var5, Class var6) throws IOException;

   JsonObjectReader createJsonObjectReader(Reader var1, long var2, Mode var4, Class var5) throws IOException;

   JsonRecordWriter createJsonRecordWriter(Writer var1, Mode var2) throws IOException;
}
