/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2027 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.properties;

import java.util.HashSet;
import java.util.Properties;
import java.util.Set;

import org.displaytag.decorator.DefaultDecoratorFactory;
import org.displaytag.exception.FactoryInstantiationException;
import org.displaytag.util.DefaultRequestHelperFactory;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * The Class TableConfigurationTest.
 */
class TableConfigurationTest {

    /**
     * Instantiates a new table configuration test.
     */
    TableConfigurationTest() {
    }

    /**
     * Overrides are local to one table.
     */
    @Test
    void overridesAreLocalToOneTable() {
        final TableProperties properties = TableProperties.getInstance(null);
        properties.setProperty(TableProperties.PROPERTY_STRING_PAGING_INVALIDPAGE, "Choose another page");
        properties.setProperty(TableProperties.PROPERTY_BOOLEAN_LEGACY_FORM_SUBMIT, "true");
        Assertions.assertEquals("Choose another page", properties.getPagingInvalidPage());
        Assertions.assertTrue(properties.getUseLegacyFormSubmit());
        Assertions.assertNotEquals("Choose another page", TableProperties.getInstance(null).getPagingInvalidPage());
    }

    /**
     * Missing factory is reported as configuration error.
     */
    @Test
    void missingFactoryIsReportedAsConfigurationError() {
        final TableProperties properties = TableProperties.getInstance(null);
        properties.setProperty(TableProperties.PROPERTY_CLASS_DECORATORFACTORY, "missing.Factory");
        Assertions.assertThrows(FactoryInstantiationException.class, properties::getDecoratorFactoryInstance);
    }

    /**
     * Sort orders round trip by name and code.
     */
    @Test
    void sortOrdersRoundTripByNameAndCode() {
        final Set<SortOrderEnum> orders = new HashSet<>();
        SortOrderEnum.iterator().forEachRemaining(orders::add);
        Assertions.assertEquals(Set.of(SortOrderEnum.ASCENDING, SortOrderEnum.DESCENDING), orders);
        for (final SortOrderEnum order : orders) {
            Assertions.assertSame(order, SortOrderEnum.fromName(order.toString()));
            Assertions.assertSame(order, SortOrderEnum.fromIntegerCode(order.getCode()));
        }
        Assertions.assertNull(SortOrderEnum.fromIntegerCode(null));
        Assertions.assertNull(SortOrderEnum.fromCode(-1));
        Assertions.assertNull(SortOrderEnum.fromName("unknown"));
    }

    /**
     * Incomplete configuration uses built in fallbacks.
     */
    @Test
    void incompleteConfigurationUsesBuiltInFallbacks() {
        final TableProperties properties = TableProperties.getInstance(null);
        // Public setters can override keys but cannot remove defaults. Only change this per-table clone.
        ReflectionTestUtils.setField(properties, "properties", new Properties());
        Assertions.assertEquals("sort", properties.getPaginationSortParam());
        Assertions.assertEquals("page", properties.getPaginationPageNumberParam());
        Assertions.assertEquals("dir", properties.getPaginationSortDirectionParam());
        Assertions.assertEquals("searchId", properties.getPaginationSearchIdParam());
        Assertions.assertEquals("asc", properties.getPaginationAscValue());
        Assertions.assertEquals("desc", properties.getPaginationDescValue());
        Assertions.assertTrue(properties.getPaginationSkipPageNumberInSort());
        Assertions.assertEquals(0, properties.getExportTypes().length);
        Assertions.assertInstanceOf(DefaultRequestHelperFactory.class, properties.getRequestHelperFactoryInstance());
        Assertions.assertInstanceOf(DefaultDecoratorFactory.class, properties.getDecoratorFactoryInstance());
    }
}
