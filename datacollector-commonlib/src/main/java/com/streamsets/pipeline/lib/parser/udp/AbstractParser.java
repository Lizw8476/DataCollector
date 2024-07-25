package com.streamsets.pipeline.lib.parser.udp;

import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import io.netty.buffer.ByteBuf;
import java.net.InetSocketAddress;
import java.util.List;

public abstract class AbstractParser {
   protected final ProtoConfigurableEntity.Context context;

   public AbstractParser(ProtoConfigurableEntity.Context context) {
      this.context = context;
   }

   public abstract List parse(ByteBuf var1, InetSocketAddress var2, InetSocketAddress var3) throws OnRecordErrorException;
}
