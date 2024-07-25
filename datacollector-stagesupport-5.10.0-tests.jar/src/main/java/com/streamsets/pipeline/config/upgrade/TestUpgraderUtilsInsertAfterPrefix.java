package com.streamsets.pipeline.config.upgrade;

import com.streamsets.pipeline.api.Config;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import org.junit.runners.Parameterized.Parameters;

@RunWith(Parameterized.class)
public class TestUpgraderUtilsInsertAfterPrefix {
   private final String afterPrefix;
   private final Set suffixes;
   private final String insertStr;
   private final List inputConfigs;
   private final int expectNumMoved;
   private final String[] expectedConfigMoves;

   public TestUpgraderUtilsInsertAfterPrefix(String afterPrefix, Set suffixes, String insertStr, List inputConfigs, int expectNumMoved, String[] expectedConfigMoves) {
      this.afterPrefix = afterPrefix;
      this.suffixes = suffixes;
      this.insertStr = insertStr;
      this.inputConfigs = inputConfigs;
      this.expectNumMoved = expectNumMoved;
      this.expectedConfigMoves = expectedConfigMoves;
   }

   @Parameters(
      name = "afterPrefix: {0}, suffixes: {1}, insertStr: {2}, expectNumMoved: {3}"
   )
   public static Collection data() throws Exception {
      List params = new LinkedList();
      params.add(new Object[]{"conf.", new HashSet(Arrays.asList("foo", "bar.field")), "newBean.", Arrays.asList(new Config("conf.foo", "1"), new Config("conf.bar.field", "2"), new Config("conf.baz", "3")), 2, new String[]{"conf.foo", "conf.newBean.foo", "conf.bar.field", "conf.newBean.bar.field"}});
      params.add(new Object[]{"conf.firstBean.", new HashSet(Arrays.asList("x", "y")), "newMiddle.", Arrays.asList(new Config("conf.secondBean.x", "1"), new Config("conf.secondBean.y", "2")), 0, new String[0]});
      return params;
   }

   @Test
   public void prependToAll() {
      List configs = new LinkedList(this.inputConfigs);
      UpgraderTestUtils.UpgradeMoveWatcher watcher = UpgraderTestUtils.snapshot(configs);
      int numMoved = UpgraderUtils.insertAfterPrefix(configs, this.afterPrefix, this.suffixes, this.insertStr);
      Assert.assertEquals((long)this.expectNumMoved, (long)numMoved);
      watcher.assertAllMoved(configs, (String[])this.expectedConfigMoves);
   }
}
