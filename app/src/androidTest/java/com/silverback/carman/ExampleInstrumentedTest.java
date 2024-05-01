package com.silverback.carman;

import static org.junit.Assert.assertEquals;
import android.content.Context;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(androidx.test.ext.junit.runners.AndroidJUnit4.class)
public class ExampleInstrumentedTest {
    @Test
    public void useAppContext() {
        Context appContext = androidx.test.core.app.ApplicationProvider.getApplicationContext();
        assertEquals("com.silverback.carman2", appContext.getPackageName());
    }
}