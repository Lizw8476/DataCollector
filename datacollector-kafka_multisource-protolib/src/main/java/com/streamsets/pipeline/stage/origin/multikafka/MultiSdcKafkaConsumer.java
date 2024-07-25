package com.streamsets.pipeline.stage.origin.multikafka;

import com.streamsets.pipeline.api.Record;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;

public interface MultiSdcKafkaConsumer {
   void subscribe(List var1);

   void subscribe(Pattern var1);

   ConsumerRecords poll(long var1);

   void unsubscribe();

   void close();

   void commitSync(Map var1);

   void addHeaders(Record var1, ConsumerRecord var2);
}
