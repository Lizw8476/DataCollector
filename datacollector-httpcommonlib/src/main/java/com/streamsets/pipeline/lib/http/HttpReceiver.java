package com.streamsets.pipeline.lib.http;

import com.streamsets.pipeline.api.Stage;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

public interface HttpReceiver {
   List init(Stage.Context var1);

   void destroy();

   boolean isApplicationIdEnabled();

   List getAppIds();

   boolean isAppIdViaQueryParamAllowed();

   String getUriPath();

   boolean validate(HttpServletRequest var1, HttpServletResponse var2) throws IOException;

   boolean process(HttpServletRequest var1, InputStream var2, HttpServletResponse var3) throws IOException;
}
