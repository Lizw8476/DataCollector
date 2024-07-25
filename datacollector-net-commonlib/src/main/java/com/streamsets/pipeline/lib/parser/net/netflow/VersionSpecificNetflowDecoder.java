package com.streamsets.pipeline.lib.parser.net.netflow;

import com.streamsets.pipeline.api.base.OnRecordErrorException;
import io.netty.buffer.ByteBuf;
import java.net.InetSocketAddress;
import java.util.List;

public interface VersionSpecificNetflowDecoder {
   void resetState();

   List parse(int var1, int var2, boolean var3, ByteBuf var4, InetSocketAddress var5, InetSocketAddress var6) throws OnRecordErrorException;
}
