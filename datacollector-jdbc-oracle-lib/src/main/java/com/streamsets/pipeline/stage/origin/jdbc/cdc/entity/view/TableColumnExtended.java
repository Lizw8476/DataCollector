package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view;

import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import org.jdbi.v3.core.mapper.reflect.ColumnName;

public class TableColumnExtended extends TableColumn {
   private String modifier;
   private Long declarationLength;
   private String characterSet;
   private String characterLengthSemantics;
   private Long charactersLength;

   public String getModifier() {
      return this.modifier;
   }

   @ColumnName("data_type_mod")
   public void setModifier(String modifier) {
      this.modifier = modifier;
   }

   @ColumnName("char_col_decl_length")
   public Long getDeclarationLength() {
      return this.declarationLength;
   }

   public void setDeclarationLength(Long declarationLength) {
      this.declarationLength = declarationLength;
   }

   @ColumnName("character_set_name")
   public String getCharacterSet() {
      return this.characterSet;
   }

   public void setCharacterSet(String characterSet) {
      this.characterSet = characterSet;
   }

   @ColumnName("char_used")
   public String getCharacterLengthSemantics() {
      return this.characterLengthSemantics;
   }

   public void setCharacterLengthSemantics(String characterLengthSemantics) {
      this.characterLengthSemantics = characterLengthSemantics;
   }

   @ColumnName("char_length")
   public Long getCharactersLength() {
      return this.charactersLength;
   }

   public void setCharactersLength(Long charactersLength) {
      this.charactersLength = charactersLength;
   }

   public void variety() {
      super.variety();
      if (this.modifier == null) {
         this.setModifier("");
      }

      if (this.declarationLength == null) {
         this.setDeclarationLength(0L);
      }

      if (this.characterSet == null) {
         this.setCharacterSet("");
      }

      if (this.characterLengthSemantics == null) {
         this.setCharacterLengthSemantics("");
      }

      if (this.charactersLength == null) {
         this.setCharactersLength(0L);
      }

   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("root", super.toString()).append("modifier", this.modifier).append("declarationLength", this.declarationLength).append("characterSet", this.characterSet).append("characterLengthSemantics", this.characterLengthSemantics).append("charactersLength", this.charactersLength).toString();
   }
}
