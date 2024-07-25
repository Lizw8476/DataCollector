package com.streamsets.pipeline.lib.jdbc.parser.sql;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import plsql.plsqlParser;

public enum BlockType {
   GENERIC_BLOCK,
   LOB_WRITE_BLOCK,
   LOB_TRIM_BLOCK,
   LOB_ERASE_BLOCK;

   private static final Logger LOG = LoggerFactory.getLogger(BlockType.class);

   public static BlockType getType(plsqlParser.BlockContext ctx) {
      BlockType blockType = GENERIC_BLOCK;

      try {
         blockType = LobOperationHandler.getBlockType(ctx);
      } catch (UnparseableSQLException | NullPointerException var3) {
         LOG.error(var3.getMessage());
         LOG.info("Default to generic block");
      }

      return blockType;
   }

   // $FF: synthetic method
   private static BlockType[] $values() {
      return new BlockType[]{GENERIC_BLOCK, LOB_WRITE_BLOCK, LOB_TRIM_BLOCK, LOB_ERASE_BLOCK};
   }
}
