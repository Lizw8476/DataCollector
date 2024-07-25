package com.streamsets.pipeline.lib.http;

import com.google.common.collect.ImmutableList;
import com.google.common.io.ByteStreams;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

public class NopHttpRequestFragmenter implements HttpRequestFragmenter {
   public List init(Stage.Context context) {
      return new ArrayList();
   }

   public void destroy() {
   }

   public boolean validate(HttpServletRequest req, HttpServletResponse res) throws IOException {
      return true;
   }

   public List fragment(InputStream is, int fragmentSizeKB, int maxSizeKB) throws IOException {
      int fragmentSizeB = fragmentSizeKB * 1000;
      int maxSizeB = maxSizeKB * 1000;
      return this.fragmentInternal(is, fragmentSizeB, maxSizeB);
   }

   List fragmentInternal(InputStream is, int fragmentSizeB, int maxSizeB) throws IOException {
      if (fragmentSizeB != maxSizeB) {
         throw new IOException(Utils.format("Invalid configuration, fragmentSize '{}' and maxSize '{}' should be the same", new Object[]{fragmentSizeB, maxSizeB}));
      } else {
         byte[] buffer = new byte[fragmentSizeB];
         int read = ByteStreams.read(is, buffer, 0, fragmentSizeB);
         if (is.read() > -1) {
            throw new IOException(Utils.format("Maximum data size '{}' exceeded", new Object[]{maxSizeB}));
         } else {
            byte[] data = buffer;
            if (read < buffer.length) {
               data = new byte[read];
               System.arraycopy(buffer, 0, data, 0, read);
            }

            return ImmutableList.of(data);
         }
      }
   }
}
