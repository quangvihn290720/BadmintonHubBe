package com.badmintonhub.application.query.port.in;

import com.badmintonhub.application.query.result.ServiceItemSummaryResult;

import java.util.List;

public interface ListServiceItemsUseCase {
    List<ServiceItemSummaryResult> listServiceItems();
}
