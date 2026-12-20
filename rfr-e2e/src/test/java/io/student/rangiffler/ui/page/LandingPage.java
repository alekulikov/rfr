package io.student.rangiffler.ui.page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;
import io.student.rangiffler.config.TestConfig;

public final class LandingPage {

  public static final String URL = TestConfig.frontUrl() + "/";

  private final Page page;
  private final Locator loginButton;
  private final Locator registerLink;

  public LandingPage(Page page) {
    this.page = page;
    this.loginButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Login").setExact(true));
    this.registerLink = page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Register").setExact(true));
  }

  @Step("Открыть гостевую страницу")
  public LandingPage open() {
    page.navigate(URL);
    return this;
  }

  @Step("Перейти к регистрации по ссылке «Register»")
  public RegisterPage goToRegister() {
    registerLink.click();
    return new RegisterPage(page);
  }

  @Step("Перейти ко входу по кнопке «Login»")
  public LoginPage goToLogin() {
    loginButton.click();
    return new LoginPage(page);
  }
}
