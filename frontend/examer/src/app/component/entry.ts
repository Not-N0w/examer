import { Component } from '@angular/core';
import { RouterLink, RouterOutlet } from '@angular/router';

@Component({
  imports: [RouterLink, RouterOutlet],
  templateUrl: './entry.html',
  styleUrl: './entry.css',
})
export class Entry {}
