/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2027 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.pagination;

import java.util.List;

import org.displaytag.model.Row;
import org.displaytag.properties.SortOrderEnum;
import org.displaytag.properties.TableProperties;
import org.displaytag.util.DefaultHref;
import org.displaytag.util.ParamEncoder;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link PaginatedListSmartListHelper}.
 */
@org.junit.jupiter.api.extension.ExtendWith(org.displaytag.test.DebugLogging.class)
class PaginatedListSmartListHelperTest {

    /**
     * Instantiates a new paginated list smart list helper test.
     */
    PaginatedListSmartListHelperTest() {
    }

    /**
     * Test indexes and list access.
     */
    @Test
    void testIndexesAndListAccess() {
        final ExposedHelper helper = new ExposedHelper(
                new TestPaginatedList(2, 3, 7, List.of(new Row("a", 0), new Row("b", 1), new Row("c", 2))),
                TableProperties.getInstance(null));

        Assertions.assertEquals(3, helper.getFirstIndexForCurrentPage());
        Assertions.assertEquals(5, helper.lastIndexCurrent());
        Assertions.assertEquals(6, helper.lastIndexFor(10));
        Assertions.assertNotNull(helper.getListForCurrentPage());
        Assertions.assertNull(helper.listFor(1));
        Assertions.assertEquals(3, helper.listFor(2).size());
    }

    /**
     * Test page navigation and search summary branches.
     */
    @Test
    void testPageNavigationAndSearchSummaryBranches() {
        final TableProperties properties = TableProperties.getInstance(null);

        final ExposedHelper zero = new ExposedHelper(new TestPaginatedList(1, 10, 0, List.of()), properties);
        Assertions.assertNotNull(zero.getPageNavigationBar(new DefaultHref("http://localhost/x"), "p"));
        Assertions.assertNotNull(zero.getSearchResultsSummary());

        final ExposedHelper one = new ExposedHelper(new TestPaginatedList(1, 10, 1, List.of(new Row("a", 0))),
                properties);
        Assertions.assertNotNull(one.getSearchResultsSummary());

        final ExposedHelper all = new ExposedHelper(
                new TestPaginatedList(1, 10, 3, List.of(new Row("a", 0), new Row("b", 1), new Row("c", 2))),
                properties);
        Assertions.assertNotNull(all.getSearchResultsSummary());

        final ExposedHelper some = new ExposedHelper(
                new TestPaginatedList(2, 2, 5, List.of(new Row("a", 2), new Row("b", 3))), properties);
        Assertions.assertNotNull(some.getPageNavigationBar(new DefaultHref("http://localhost/x"), "p"));
        Assertions.assertNotNull(some.getSearchResultsSummary());
        Assertions.assertTrue(some.toString().contains("paginatedList"));
    }

    /**
     * The Class ExposedHelper.
     */
    private static final class ExposedHelper extends PaginatedListSmartListHelper {
        /**
         * Instantiates a new exposed helper.
         *
         * @param paginatedList
         *            the paginated list
         * @param tableProperties
         *            the table properties
         */
        private ExposedHelper(final PaginatedList<Row> paginatedList, final TableProperties tableProperties) {
            super(paginatedList, tableProperties);
        }

        /**
         * Last index current.
         *
         * @return the int
         */
        private int lastIndexCurrent() {
            return this.getLastIndexForCurrentPage();
        }

        /**
         * Last index for.
         *
         * @param pageNumber
         *            the page number
         *
         * @return the int
         */
        private int lastIndexFor(final int pageNumber) {
            return this.getLastIndexForPage(pageNumber);
        }

        /**
         * List for.
         *
         * @param pageNumber
         *            the page number
         *
         * @return the list
         */
        private List<Row> listFor(final int pageNumber) {
            return this.getListForPage(pageNumber);
        }
    }

    /**
     * The Class TestPaginatedList.
     */
    private static final class TestPaginatedList implements PaginatedList<Row> {
        /** The page number. */
        private final int pageNumber;
        /** The per page. */
        private final int perPage;
        /** The full size. */
        private final int fullSize;
        /** The list. */
        private final List<Row> list;

        /**
         * Instantiates a new test paginated list.
         *
         * @param pageNumber
         *            the page number
         * @param perPage
         *            the per page
         * @param fullSize
         *            the full size
         * @param list
         *            the list
         */
        private TestPaginatedList(final int pageNumber, final int perPage, final int fullSize, final List<Row> list) {
            this.pageNumber = pageNumber;
            this.perPage = perPage;
            this.fullSize = fullSize;
            this.list = list;
        }

        @Override
        public List<Row> getList() {
            return this.list;
        }

        @Override
        public int getPageNumber() {
            return this.pageNumber;
        }

        @Override
        public int getObjectsPerPage() {
            return this.perPage;
        }

        @Override
        public int getFullListSize() {
            return this.fullSize;
        }

        @Override
        public String getSortCriterion() {
            return "name";
        }

        @Override
        public SortOrderEnum getSortDirection() {
            return SortOrderEnum.ASCENDING;
        }

        @Override
        public String getSearchId() {
            return "search";
        }
    }

    /**
     * Handles empty and out of range pages.
     */
    @Test
    void handlesEmptyAndOutOfRangePages() {
        Assertions.assertFalse(new ParamEncoder("table").isParameterEncoded(null));
        final TableProperties props = TableProperties.getInstance(null);
        final SmartListHelper empty = new SmartListHelper(List.of(), 0, 5, props, false);
        empty.setCurrentPage(-2);
        Assertions.assertEquals(0, empty.getFirstIndexForPage(-2));
        Assertions.assertTrue(empty.getListForCurrentPage().isEmpty());
        Assertions.assertFalse(empty.getSearchResultsSummary().isBlank());
        Assertions.assertNotNull(empty.getPageNavigationBar(new DefaultHref("/"), "page"));
        for (final int page : new int[] { 1, 3 }) {
            final ExposedHelper helper = new ExposedHelper(new TestPaginatedList(page, 2, 5, List.of(new Row("a", 0))),
                    props);
            Assertions.assertEquals(4, helper.getFirstIndexForPage(7));
            Assertions.assertEquals(4, helper.getLastIndexForPage(7));
            Assertions.assertTrue(helper.getPageNavigationBar(new DefaultHref("/"), "page").contains("page=2"));
        }
    }
}
