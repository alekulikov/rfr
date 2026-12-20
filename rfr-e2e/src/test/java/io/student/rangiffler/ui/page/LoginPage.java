package io.student.rangiffler.ui.page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

public final class LoginPage {

  private final Page page;
  private final Locator usernameInput;
  private final Locator passwordInput;
  private final Locator signInButton;
  private final Locator errorMessage;

  public LoginPage(Page page) {
    this.page = page;
    this.usernameInput = page.getByRole(
        AriaRole.TEXTBOX, new Page.GetByRoleOptions().setName("Username").setExact(true));
    this.passwordInput = page.getByPlaceholder("Type your password");
    this.signInButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Sign in").setExact(true));
    this.errorMessage = page.getByText("Bad credentials");
  }

  @Step("Ввести имя пользователя {username}")
  public LoginPage setUsername(String username) {
    usernameInput.fill(username);
    return this;
  }

  @Step("Ввести пароль")
  public LoginPage setPassword(String password) {
    passwordInput.fill(password);
    return this;
  }

  @Step("Заполнить форму входа для пользователя {username}")
  public LoginPage fillSignInForm(String username, String password) {
    return setUsername(username)
        .setPassword(password);
  }

  @Step("Нажать «Sign in»")
  public LoginPage submit() {
    signInButton.click();
    return this;
  }

  @Step("Войти под пользователем {username}")
  public MainPage signIn(String username, String password) {
    fillSignInForm(username, password).submit();
    return new MainPage(page);
  }

  @Step("Попытаться войти под пользователем {username}")
  public LoginPage tryToSignIn(String username, String password) {
    return fillSignInForm(username, password).submit();
  }

  @Step("Проверить, что вход не выполнен и отображается ошибка «Bad credentials»")
  public LoginPage checkThatSignInFailed() {
    assertThat(signInButton).isVisible();
    assertThat(errorMessage).isVisible();
    return this;
  }
}
