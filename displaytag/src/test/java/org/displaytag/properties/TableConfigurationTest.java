/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2027 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.properties;

import java.util.HashSet;
import java.util.Set;

import org.displaytag.exception.FactoryInstantiationException;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class TableConfigurationTest {

    @Test
    void overridesAreLocalToOneTable() {
        final TableProperties properties = TableProperties.getInstance(null);
        properties.setProperty(TableProperties.PROPERTY_STRING_PAGING_INVALIDPAGE, "Choose another page");
        properties.setProperty(TableProperties.PROPERTY_BOOLEAN_LEGACY_FORM_SUBMIT, "true");
        Assertions.assertEquals("Choose another page", properties.getPagingInvalidPage());
        Assertions.assertTrue(properties.getUseLegacyFormSubmit());
        Assertions.assertNotEquals("Choose another page", TableProperties.getInstance(null).getPagingInvalidPage());
    }

    @Test
    void missingFactoryIsReportedAsConfigurationError() {
        final TableProperties properties = TableProperties.getInstance(null);
        properties.setProperty(TableProperties.PROPERTY_CLASS_DECORATORFACTORY, "missing.Factory");
        Assertions.assertThrows(FactoryInstantiationException.class, properties::getDecoratorFactoryInstance);
    }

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
}
