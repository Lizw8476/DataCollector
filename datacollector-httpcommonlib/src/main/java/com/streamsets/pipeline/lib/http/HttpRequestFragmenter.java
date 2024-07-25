package com.streamsets.pipeline.lib.http;

import com.streamsets.pipeline.api.Stage;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

public interface HttpRequestFragmenter {
   List init(Stage.Context var1);

   void destroy();

   boolean validate(HttpServletRequest var1, HttpServletResponse var2) throws IOException;

   List fragment(InputStream var1, int var2, int var3) throws IOException;
}
