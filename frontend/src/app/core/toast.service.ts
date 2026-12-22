import {Injectable,signal} from '@angular/core';

export interface Toast{
    id:number;
    title: string;
    body?:string;
    tone: 'red' | 'green' | 'amber' | 'slate';
}

@Injectable({providedIn: 'root'})
export class ToastService{
    readonly toasts = signal<Toast[]>([]);
    private seq =0;
    push(title:string , body?: string, tone: Toast['tone'] = 'red'): void{
        const id=++this.seq;
        this.toasts.update((t) => [...t,{id,title,body,tone}]);
        setTimeout(()=> this.dismiss(id), 6000);
    }

    dismiss(id: number):void{
        this.toasts.update((t)=> t.filter((x)=> x.id !== id));
    }
}
