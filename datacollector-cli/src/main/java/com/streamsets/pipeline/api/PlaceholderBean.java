package com.streamsets.pipeline.api;

public class PlaceholderBean implements Placeholder {
   private String text;

   public PlaceholderBean() {
   }

   public PlaceholderBean(Placeholder annotation) {
      this.setText(annotation.text());
   }

   public String getText() {
      return this.text;
   }

   public void setText(String text) {
      this.text = text;
   }

   public String text() {
      return this.getText();
   }

   public Class annotationType() {
      return Placeholder.class;
   }
}
