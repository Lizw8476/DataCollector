package com.streamsets.pipeline.lib.rabbitmq.config;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   RABBITMQ_01("Failed to connect to RabbitMQ: '{}'"),
   RABBITMQ_02("Failed to acknowledge offset '{}': {}"),
   RABBITMQ_03("Invalid URI provided: {}"),
   RABBITMQ_04("Failed to parse record from received message: '{}'"),
   RABBITMQ_05("Connection to RabbitMQ has been lost."),
   RABBITMQ_06("Exchange name cannot be empty. To bind only to the default (nameless) exchange, remove all bindings."),
   RABBITMQ_07("Failed to write record to RabbitMQ: {}"),
   RABBITMQ_08("RabbitMQ error - Records are returned, check Mandatory flag. ReplyCode - {}, ReplyText - {}, Exchange - {}, RoutingKey - {}"),
   RABBITMQ_09("Invalid Configuration Value - {} for {}"),
   RABBITMQ_10("Queue name can not be empty. The RabbitMQ Consumer needs a specific queue to read from."),
   RABBITMQ_11("Batch size greater than maximal batch size allowed in sdc.properties, maxBatchSize: {}");

   private final String msg;

   private Errors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static Errors[] $values() {
      return new Errors[]{RABBITMQ_01, RABBITMQ_02, RABBITMQ_03, RABBITMQ_04, RABBITMQ_05, RABBITMQ_06, RABBITMQ_07, RABBITMQ_08, RABBITMQ_09, RABBITMQ_10, RABBITMQ_11};
   }
}
