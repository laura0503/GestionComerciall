import { ApplicationConfig, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';
//"Angular, aprende a crear HttpClient"
import { routes } from './app.routes';

export const appConfig: ApplicationConfig = { // export = public y const = final, pero se usuiuliza mas y let para cambair de valor
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes),
    provideHttpClient()
  ]
};
