package io.student.rangiffler.ui.page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.ui.component.Header;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

public final class MainPage {

  public static final String URL = TestConfig.frontUrl() + "/my-travels";

  private final Page page;
  private final Locator travelsMapHeading;
  private final Locator photosHeading;
  private final Locator onlyMyTravelsButton;
  private final Locator addPhotoButton;
  private final Header header;

  public MainPage(Page page) {
    this.page = page;
    this.travelsMapHeading = page.getByRole(
        AriaRole.HEADING, new Page.GetByRoleOptions().setName("Travels map").setExact(true));
    this.photosHeading = page.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName("Photos").setExact(true));
    this.onlyMyTravelsButton = page.getByRole(
        AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Only my travels").setExact(true));
    this.addPhotoButton = page.getByRole(
        AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Add photo").setExact(true));
    this.header = new Header(page);
  }

  public Header header() {
    return header;
  }

  @Step("Открыть страницу «My travels»")
  public MainPage open() {
    page.navigate(URL);
    return this;
  }

  @Step("Проверить, что открыта страница «My travels»")
  public MainPage checkThatPageIsOpened() {
    assertThat(page).hasURL(URL);
    assertThat(travelsMapHeading).isVisible();
    assertThat(photosHeading).isVisible();
    assertThat(onlyMyTravelsButton).hasAttribute("aria-pressed", "true");
    assertThat(addPhotoButton).isVisible();
    return this;
  }
}
