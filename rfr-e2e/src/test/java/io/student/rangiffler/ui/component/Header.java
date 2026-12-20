package io.student.rangiffler.ui.component;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;
import io.student.rangiffler.ui.page.ProfilePage;

public final class Header {

  private final Page page;
  private final Locator profileLink;

  public Header(Page page) {
    this.page = page;
    this.profileLink = page.getByRole(AriaRole.BANNER)
        .getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName("Profile").setExact(true));
  }

  @Step("Перейти в профиль")
  public ProfilePage goToProfile() {
    profileLink.click();
    return new ProfilePage(page);
  }
}
